package com.almis.awe.security.audit;

import com.almis.awe.config.PasswordEncoderType;
import com.almis.awe.dao.UserDAO;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.dto.User;
import com.almis.awe.model.security.audit.SecurityAuditCause;
import com.almis.awe.model.security.audit.SecurityAuditEventType;
import com.almis.awe.model.security.audit.SecurityAuditOutcome;
import com.almis.awe.security.authentication.encoder.AwePasswordEncoder;
import com.almis.awe.service.EncodeService;
import com.almis.awe.service.QueryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserAccountAuditServiceTest {

  private final RecordingSecurityAudit audit = new RecordingSecurityAudit();
  private final QueryService queryService = mock(QueryService.class);
  private final LoginAttemptService attempts = mock(LoginAttemptService.class);
  private final UserDAO userDAO = mock(UserDAO.class);
  private final PasswordEncoder encoder = new AwePasswordEncoder(PasswordEncoderType.BCRYPT);
  private final UserAccountAuditService service = new UserAccountAuditService(audit.service(), queryService, attempts,
    provider(userDAO), provider(encoder));

  @Test
  void unlockingAUserIsAuditedAndClearsItsFailures() throws AWException {
    stubUsers(user("jdoe  ", "1"));

    service.auditUserUpdate(7, 0, 0);

    assertThat(audit.events()).extracting("type", "cause", "username")
      .containsExactly(tuple(SecurityAuditEventType.ACCOUNT_UNLOCKED, SecurityAuditCause.ADMINISTRATOR, "jdoe"));
    verify(attempts).resetFailures("jdoe");
  }

  @Test
  void lockingAUserIsAudited() throws AWException {
    stubUsers(user("jdoe", "0"));

    service.auditUserUpdate(7, 1, 0);

    assertThat(audit.events()).extracting("type", "cause")
      .containsExactly(tuple(SecurityAuditEventType.ACCOUNT_LOCKED, SecurityAuditCause.ADMINISTRATOR));
    verify(attempts, never()).resetFailures(any());
  }

  @Test
  void aPasswordResetIsAuditedAndUnlocks() throws AWException {
    stubUsers(user("jdoe", "1"));

    service.auditUserUpdate(7, 1, 1);

    assertThat(audit.events()).extracting("type").containsExactly(SecurityAuditEventType.ACCOUNT_UNLOCKED, SecurityAuditEventType.PASSWORD_RESET);
  }

  @Test
  void unlockingSomeUsersIsAuditedPerUser() throws AWException {
    stubUsers(user("ann", "1"), user("bob", "1"));

    service.auditUserUpdate(List.of(1, 2), 0, 0);

    assertThat(audit.events()).extracting("type", "cause", "username")
      .containsExactly(tuple(SecurityAuditEventType.ACCOUNT_UNLOCKED, SecurityAuditCause.ADMINISTRATOR, "ann"),
        tuple(SecurityAuditEventType.ACCOUNT_UNLOCKED, SecurityAuditCause.ADMINISTRATOR, "bob"));
    verify(attempts).resetFailures("ann");
    verify(attempts).resetFailures("bob");
    ArgumentCaptor<ObjectNode> parameters = ArgumentCaptor.forClass(ObjectNode.class);
    verify(queryService).launchPrivateQuery(eq(UserAccountAuditService.USER_STATUS_QUERY), parameters.capture());
    assertThat(parameters.getValue().get("IdeOpe").toString()).isEqualTo("[1,2]");
  }

  @Test
  void aListUpdateOnlyAuditsTheUsersWhoseLockChanges() throws AWException {
    stubUsers(user("ann", "0"), user("bob", "1"));

    service.auditUserUpdate(List.of(1, 2), 1, 0);

    assertThat(audit.events()).extracting("type", "username")
      .containsExactly(tuple(SecurityAuditEventType.ACCOUNT_LOCKED, "ann"));
  }

  @Test
  void anEmptyListIsNotAudited() throws AWException {
    service.auditUserUpdate(List.of(), 0, 0);

    assertThat(audit.events()).isEmpty();
    verify(queryService, never()).launchPrivateQuery(anyString(), any(ObjectNode.class));
  }

  @Test
  void anUpdateThatDoesNotTouchTheLockIsNotAudited() throws AWException {
    stubUsers(user("jdoe", "0"));

    service.auditUserUpdate(7, 0, 0);

    assertThat(audit.events()).isEmpty();
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', value = {
    "status and profile | 0 | 2 | Jane Doe | jdoe@almis.example | administrator: admin; fields: status, profile",
    "email set          | 1 | 1 | Jane Doe | new@almis.example  | administrator: admin; fields: email",
    "name and email     | 1 | 1 | Jane     |                    | administrator: admin; fields: name, email",
    // Text is compared as written: spaces around are a real change
    "name with spaces   | 1 | 1 | ' Jane Doe ' | jdoe@almis.example | administrator: admin; fields: name"})
  void anUpdateOfUserDataPublishesTheNamesOfTheChangedFields(String description, String status, String profile,
                                                             String name, String email, String detail) throws AWException {
    asAdministrator("admin");
    stubUsers(storedUser());

    service.auditUserChanges(List.of(7), 0, 0, status, profile, name, email, "es-ES", "3", "home", "general", "", null, null);

    assertThat(audit.events()).extracting("type", "outcome", "cause", "username", "detail")
      .containsExactly(tuple(SecurityAuditEventType.USER_UPDATED, SecurityAuditOutcome.SUCCESS,
        SecurityAuditCause.ADMINISTRATOR, "jdoe", detail));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', value = {
    // Same values as stored: null and empty are the same, numeric fields compare by value
    "unchanged             | 0 | 0 | 1   | Jane Doe | ''  |",
    // A lock change and a password reset keep their own events and are not fields
    "locked                | 1 | 0 | 1.0 | Jane Doe | ''  | ACCOUNT_LOCKED",
    "password reset        | 0 | 1 | 01  | Jane Doe |     | PASSWORD_RESET"})
  void accountChangesWithoutDataChangesPublishNoUserUpdate(String description, int locked, int passwordUpdate,
                                                           String profile, String name, String webPrinter,
                                                           SecurityAuditEventType expected) throws AWException {
    stubUsers(storedUser());

    service.auditUserChanges(List.of(7), locked, passwordUpdate, "1", profile, name, "jdoe@almis.example", "es-ES",
      "3", "home", "general", null, webPrinter, null);

    assertThat(audit.events()).extracting("type")
      .containsExactlyElementsOf(expected == null ? List.of() : List.of(expected));
  }

  @Test
  void aPasswordChangeIsASuccessWhenTheStoredHashMatchesTheNewPassword() throws AWException {
    when(userDAO.findByUserName("jdoe")).thenReturn(new User().setUsername("jdoe").setPassword(encoder.encode("new")));

    service.auditPasswordChange(" jdoe ", "new");

    assertThat(audit.events()).extracting("type", "outcome", "cause", "username")
      .containsExactly(tuple(SecurityAuditEventType.PASSWORD_CHANGE, SecurityAuditOutcome.SUCCESS, null, "jdoe"));
    verify(queryService, never()).launchPrivateQuery(anyString(), any(ObjectNode.class));
  }

  @Test
  void aPasswordChangeIsASuccessWithALegacyStoredHash() throws AWException {
    when(userDAO.findByUserName("jdoe")).thenReturn(new User().setUsername("jdoe").setPassword(EncodeService.encodeRipEmd160("new") + "  "));

    service.auditPasswordChange("jdoe", "new");

    assertThat(audit.events()).extracting("outcome").containsExactly(SecurityAuditOutcome.SUCCESS);
  }

  @Test
  void aPasswordChangeIsAFailureWhenTheStoredHashIsNotTheNewPassword() throws AWException {
    // A wrong current password updates nothing, so the stored hash is still the previous password
    when(userDAO.findByUserName("jdoe")).thenReturn(new User().setUsername("jdoe").setPassword(encoder.encode("previous")));

    service.auditPasswordChange("jdoe", "new");

    assertThat(audit.events()).extracting("type", "outcome", "cause", "username")
      .containsExactly(tuple(SecurityAuditEventType.PASSWORD_CHANGE, SecurityAuditOutcome.FAILURE, SecurityAuditCause.BAD_CREDENTIALS, "jdoe"));
  }

  @Test
  void aPasswordChangeOfAnUnknownUserIsAFailure() throws AWException {
    when(userDAO.findByUserName("ghost")).thenThrow(new UsernameNotFoundException("ghost"));

    service.auditPasswordChange("ghost", "new");

    assertThat(audit.events()).extracting("outcome", "cause", "username")
      .containsExactly(tuple(SecurityAuditOutcome.FAILURE, SecurityAuditCause.BAD_CREDENTIALS, "ghost"));
  }

  @Test
  void aPasswordChangeWithoutUserDaoIsAFailure() throws AWException {
    UserAccountAuditService withoutUsers = new UserAccountAuditService(audit.service(), queryService, attempts,
      provider(null), provider(encoder));

    withoutUsers.auditPasswordChange("jdoe", "new");

    assertThat(audit.events()).extracting("outcome").containsExactly(SecurityAuditOutcome.FAILURE);
  }

  @Test
  void secondFactorResetsAreAuditedPerUser() throws AWException {
    stubUsers(user("ann", "0"), user("bob", "0"));

    service.auditTotpReset(List.of(1, 2));

    assertThat(audit.events()).extracting("type", "username")
      .containsExactly(tuple(SecurityAuditEventType.TOTP_RESET, "ann"), tuple(SecurityAuditEventType.TOTP_RESET, "bob"));
  }

  private void stubUsers(Map<String, CellData>... rows) throws AWException {
    when(queryService.launchPrivateQuery(eq(UserAccountAuditService.USER_STATUS_QUERY), any(ObjectNode.class)))
      .thenReturn(new ServiceData().setDataList(dataList(rows)));
  }

  private void asAdministrator(String administrator) {
    AweSession session = mock(AweSession.class);
    when(session.getUser()).thenReturn(administrator);
    ApplicationContext context = mock(ApplicationContext.class);
    when(context.getBean(AweSession.class)).thenReturn(session);
    service.setApplicationContext(context);
  }

  /**
   * Stored user: active, profile 1, Jane Doe, jdoe@almis.example, es-ES, theme 3, initial screen home, restriction
   * general, no email server and no printers
   */
  private static Map<String, CellData> storedUser() {
    Map<String, CellData> row = user("jdoe", "0");
    row.put("status", new CellData(1));
    row.put("profile", new CellData(1));
    row.put("name", new CellData("Jane Doe"));
    row.put("email", new CellData("jdoe@almis.example"));
    row.put("language", new CellData("es-ES"));
    row.put("theme", new CellData(3));
    row.put("initialScreen", new CellData("home"));
    row.put("restriction", new CellData("general"));
    row.put("emailServer", new CellData((String) null));
    row.put("webPrinter", new CellData(""));
    return row;
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> provider(T bean) {
    ObjectProvider<T> provider = mock(ObjectProvider.class);
    lenient().when(provider.getIfAvailable()).thenReturn(bean);
    return provider;
  }

  @SafeVarargs
  private static DataList dataList(Map<String, CellData>... rows) {
    DataList dataList = new DataList();
    for (Map<String, CellData> row : rows) {
      dataList.addRow(row);
    }
    return dataList;
  }

  private static Map<String, CellData> user(String name, String locked) {
    Map<String, CellData> row = new HashMap<>();
    row.put("user", new CellData(name));
    row.put("locked", new CellData(locked));
    return row;
  }
}
