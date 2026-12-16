package com.almis.awe.security.audit;

import com.almis.awe.config.ServiceConfig;
import com.almis.awe.dao.UserDAO;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.dto.User;
import com.almis.awe.model.security.audit.SecurityAuditCause;
import com.almis.awe.model.security.audit.SecurityAuditEvent;
import com.almis.awe.model.security.audit.SecurityAuditEventType;
import com.almis.awe.model.security.audit.SecurityAuditOutcome;
import com.almis.awe.service.QueryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Security audit of the user account changes made through the generic screens: lock, unlock, password reset and data
 * update by an administrator, password changes and second factor resets. Called from the maintain descriptors with
 * {@code <serve>}; the events are published once the maintain transaction commits.
 */
public class UserAccountAuditService extends ServiceConfig {

  /** Query reading the user name, lock flag and data of users by identifier */
  public static final String USER_STATUS_QUERY = "UsrGetSecSta";

  // Data of the user that UsrUpd writes: aliases of USER_STATUS_QUERY and names of the USER_UPDATED detail
  private static final String STATUS = "status";
  private static final String PROFILE = "profile";
  private static final String NAME = "name";
  private static final String EMAIL = "email";
  private static final String LANGUAGE = "language";
  private static final String THEME = "theme";
  private static final String INITIAL_SCREEN = "initialScreen";
  private static final String RESTRICTION = "restriction";
  private static final String EMAIL_SERVER = "emailServer";
  private static final String WEB_PRINTER = "webPrinter";
  private static final String PC_PRINTER = "pcPrinter";
  private static final List<String> FIELDS = List.of(STATUS, PROFILE, NAME, EMAIL, LANGUAGE, THEME, INITIAL_SCREEN,
    RESTRICTION, EMAIL_SERVER, WEB_PRINTER, PC_PRINTER);
  // Numeric columns: compared by value (a stored 1 is the 1.0 of some databases); the rest is text, compared as written
  private static final List<String> NUMERIC_FIELDS = List.of(STATUS, PROFILE, THEME, EMAIL_SERVER);

  private final SecurityAuditService securityAuditService;
  private final QueryService queryService;
  private final LoginAttemptService loginAttemptService;
  private final ObjectProvider<UserDAO> userDAO;
  private final ObjectProvider<PasswordEncoder> passwordEncoder;

  /**
   * Constructor
   *
   * @param securityAuditService Security audit service
   * @param queryService         Query service
   * @param loginAttemptService  Login attempt service
   * @param userDAO              User DAO, reads the stored password hash of a password change
   * @param passwordEncoder      Password encoder, checks the new password against the stored hash
   */
  public UserAccountAuditService(SecurityAuditService securityAuditService, QueryService queryService,
                                 LoginAttemptService loginAttemptService, ObjectProvider<UserDAO> userDAO,
                                 ObjectProvider<PasswordEncoder> passwordEncoder) {
    this.securityAuditService = securityAuditService;
    this.queryService = queryService;
    this.loginAttemptService = loginAttemptService;
    this.userDAO = userDAO;
    this.passwordEncoder = passwordEncoder;
  }

  /**
   * An administrator updates a user: launched before the update, it compares the stored lock flag with the new one.
   * A password reset also unlocks the user. Unlocking clears the failed logins of the automatic lockout.
   *
   * @param userId         User identifier
   * @param locked         New lock flag (1 locked)
   * @param passwordUpdate 1 when the password is reset
   * @return Empty service data
   * @throws AWException Error reading the user
   */
  public ServiceData auditUserUpdate(Integer userId, Integer locked, Integer passwordUpdate) throws AWException {
    return auditUserUpdate(userId == null ? null : List.of(userId), locked, passwordUpdate);
  }

  /**
   * An administrator updates some users (the grid of the users screen sends the identifiers as a list): each user is
   * audited as {@link #auditUserUpdate(Integer, Integer, Integer)} does.
   *
   * @param userIds        User identifiers
   * @param locked         New lock flag (1 locked)
   * @param passwordUpdate 1 when the password is reset
   * @return Empty service data
   * @throws AWException Error reading the users
   */
  public ServiceData auditUserUpdate(List<Integer> userIds, Integer locked, Integer passwordUpdate) throws AWException {
    return auditUsers(userIds, locked, passwordUpdate, Map.of());
  }

  /**
   * An administrator updates the data of a user in the users screen (UsrUpd): launched before the update, it audits
   * the lock and password reset as {@link #auditUserUpdate(List, Integer, Integer)} does, and publishes
   * {@link SecurityAuditEventType#USER_UPDATED} with the names of the fields whose new value differs from the stored
   * one (never the values). Null and empty are the same value, numeric fields compare by value and text as written.
   *
   * @param userIds        User identifiers
   * @param locked         New lock flag (1 locked)
   * @param passwordUpdate 1 when the password is reset
   * @param status         New status (active flag)
   * @param profile        New profile identifier
   * @param name           New full name
   * @param email          New email address
   * @param language       New language
   * @param theme          New theme identifier
   * @param initialScreen  New initial screen
   * @param restriction    New restriction
   * @param emailServer    New email server identifier
   * @param webPrinter     New web printer
   * @param pcPrinter      New PC printer
   * @return Empty service data
   * @throws AWException Error reading the users
   */
  @SuppressWarnings("java:S107") // One parameter per column of the user that UsrUpd writes
  public ServiceData auditUserChanges(List<Integer> userIds, Integer locked, Integer passwordUpdate, String status,
                                      String profile, String name, String email, String language, String theme,
                                      String initialScreen, String restriction, String emailServer,
                                      String webPrinter, String pcPrinter) throws AWException {
    Map<String, String> values = new LinkedHashMap<>();
    values.put(STATUS, status);
    values.put(PROFILE, profile);
    values.put(NAME, name);
    values.put(EMAIL, email);
    values.put(LANGUAGE, language);
    values.put(THEME, theme);
    values.put(INITIAL_SCREEN, initialScreen);
    values.put(RESTRICTION, restriction);
    values.put(EMAIL_SERVER, emailServer);
    values.put(WEB_PRINTER, webPrinter);
    values.put(PC_PRINTER, pcPrinter);
    return auditUsers(userIds, locked, passwordUpdate, values);
  }

  private ServiceData auditUsers(List<Integer> userIds, Integer locked, Integer passwordUpdate,
                                 Map<String, String> values) throws AWException {
    if (!securityAuditService.isEnabled() && !loginAttemptService.isEnabled() || userIds == null || userIds.isEmpty()) {
      return new ServiceData();
    }
    boolean reset = Integer.valueOf(1).equals(passwordUpdate);
    boolean nowLocked = !reset && Integer.valueOf(1).equals(locked);
    for (UserStatus user : userStatus(userIds)) {
      if (user.locked() && !nowLocked) {
        loginAttemptService.resetFailures(user.name());
        administratorEvent(SecurityAuditEventType.ACCOUNT_UNLOCKED, user.name());
      } else if (!user.locked() && nowLocked) {
        administratorEvent(SecurityAuditEventType.ACCOUNT_LOCKED, user.name());
      }
      if (reset) {
        administratorEvent(SecurityAuditEventType.PASSWORD_RESET, user.name());
      }
      List<String> changed = values.entrySet().stream()
        .filter(value -> !sameValue(value.getKey(), user.fields().get(value.getKey()), value.getValue()))
        .map(Map.Entry::getKey)
        .toList();
      if (securityAuditService.isEnabled() && !changed.isEmpty()) {
        administratorEvent(SecurityAuditEventType.USER_UPDATED, user.name(), "fields: " + String.join(", ", changed));
      }
    }
    return new ServiceData();
  }

  /**
   * A user changed the password: launched after the update, it checks that the new password is stored (a wrong
   * current password updates nothing). The stored hash is salted, so it is checked with the password encoder.
   *
   * @param user     User name
   * @param password New password
   * @return Empty service data
   */
  public ServiceData auditPasswordChange(String user, String password) {
    if (!securityAuditService.isEnabled() || user == null) {
      return new ServiceData();
    }
    if (isStoredPassword(user.trim(), password)) {
      securityAuditService.success(SecurityAuditEventType.PASSWORD_CHANGE, user.trim(), null);
    } else {
      securityAuditService.failure(SecurityAuditEventType.PASSWORD_CHANGE, user.trim(), SecurityAuditCause.BAD_CREDENTIALS, null);
    }
    return new ServiceData();
  }

  /**
   * An administrator reset the second factor of some users
   *
   * @param userIds User identifiers
   * @return Empty service data
   * @throws AWException Error reading the users
   */
  public ServiceData auditTotpReset(List<Integer> userIds) throws AWException {
    if (!securityAuditService.isEnabled() || userIds == null || userIds.isEmpty()) {
      return new ServiceData();
    }
    for (UserStatus user : userStatus(userIds)) {
      administratorEvent(SecurityAuditEventType.TOTP_RESET, user.name());
    }
    return new ServiceData();
  }

  private boolean isStoredPassword(String user, String password) {
    UserDAO users = userDAO.getIfAvailable();
    PasswordEncoder encoder = passwordEncoder.getIfAvailable();
    if (users == null || encoder == null) {
      return false;
    }
    try {
      User storedUser = users.findByUserName(user);
      return storedUser != null && encoder.matches(password, storedUser.getPassword());
    } catch (UsernameNotFoundException exc) {
      return false;
    }
  }

  private void administratorEvent(SecurityAuditEventType type, String username) {
    administratorEvent(type, username, null);
  }

  private void administratorEvent(SecurityAuditEventType type, String username, String detail) {
    String administrator = getSession() == null ? null : getSession().getUser();
    List<String> details = new ArrayList<>();
    if (administrator != null) {
      details.add("administrator: " + administrator);
    }
    if (detail != null) {
      details.add(detail);
    }
    securityAuditService.publish(SecurityAuditEvent.builder()
      .type(type)
      .outcome(SecurityAuditOutcome.SUCCESS)
      .cause(SecurityAuditCause.ADMINISTRATOR)
      .username(username)
      .detail(details.isEmpty() ? null : String.join("; ", details))
      .build());
  }

  /**
   * Whether the stored value of a field and the new one are the same: null and empty are the same (UsrUpd writes an
   * empty value as null), numeric fields compare by value and text fields as written
   */
  private static boolean sameValue(String field, String stored, String value) {
    String storedValue = stored == null || stored.isEmpty() ? null : stored;
    String newValue = value == null || value.isEmpty() ? null : value;
    if (storedValue == null || newValue == null || storedValue.equals(newValue) || !NUMERIC_FIELDS.contains(field)) {
      return Objects.equals(storedValue, newValue);
    }
    try {
      return new BigDecimal(storedValue.trim()).compareTo(new BigDecimal(newValue.trim())) == 0;
    } catch (NumberFormatException exc) {
      return false;
    }
  }

  private List<UserStatus> userStatus(List<Integer> userIds) throws AWException {
    ArrayNode ids = JsonNodeFactory.instance.arrayNode();
    userIds.forEach(ids::add);
    ObjectNode parameters = JsonNodeFactory.instance.objectNode();
    parameters.set("IdeOpe", ids);
    DataList result = queryService.launchPrivateQuery(USER_STATUS_QUERY, parameters).getDataList();
    List<UserStatus> users = new ArrayList<>();
    if (result != null) {
      for (Map<String, CellData> row : result.getRows()) {
        CellData name = row.get("user");
        CellData locked = row.get("locked");
        if (name != null && name.getStringValue() != null) {
          users.add(new UserStatus(name.getStringValue().trim(), locked != null && "1".equals(String.valueOf(locked.getStringValue()).trim()), storedFields(row)));
        }
      }
    }
    return users;
  }

  /**
   * Stored data of a user row that UsrUpd writes, by field name
   */
  private static Map<String, String> storedFields(Map<String, CellData> row) {
    Map<String, String> fields = new HashMap<>();
    for (String field : FIELDS) {
      CellData value = row.get(field);
      fields.put(field, value == null ? null : value.getStringValue());
    }
    return fields;
  }

  /**
   * Stored user: name, lock flag and the data that UsrUpd writes, by field name
   */
  private record UserStatus(String name, boolean locked, Map<String, String> fields) {
  }
}
