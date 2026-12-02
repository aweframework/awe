package com.almis.awe.session;

import com.almis.awe.config.SecurityConfigProperties;
import com.almis.awe.config.SessionConfigProperties;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.component.AweRequest;
import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.component.AweUserDetails;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.dto.UserProfile;
import com.almis.awe.model.entities.actions.ClientAction;
import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.tracker.AweClientTracker;
import com.almis.awe.model.tracker.AweConnectionTracker;
import com.almis.awe.service.BroadcastService;
import com.almis.awe.service.MenuService;
import com.almis.awe.service.QueryService;
import com.almis.awe.service.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.almis.awe.model.constant.AweConstants.SESSION_FAILURE;
import static com.almis.awe.model.constant.AweConstants.SESSION_PROFILE;
import static com.almis.awe.model.constant.AweConstants.SESSION_PROFILES;
import static com.almis.awe.model.constant.AweConstants.SESSION_RESTRICTION;
import static com.almis.awe.model.constant.AweConstants.SESSION_RESTRICTIONS;
import static com.almis.awe.model.constant.AweConstants.SESSION_USER_RESTRICTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AweSessionDetailsTest {

  @InjectMocks
  private AweSessionDetails aweSessionDetails;

  @Mock
  private SessionConfigProperties sessionConfigProperties;

  @Mock
  private SecurityConfigProperties securityConfigProperties;

  @Mock
  private AuthenticationException authenticationException;

  @Mock
  private ApplicationContext applicationContext;

  @Mock
  private AweSession aweSession;

  @Mock
  private AweRequest aweRequest;

  @Mock
  private AweElements aweElements;

  @Mock
  private SessionService sessionService;

  @Mock
  private AweClientTracker clientTracker;

  @Mock
  private AweConnectionTracker connectionTracker;

  @Mock
  private QueryService queryService;

  @Mock
  private BroadcastService broadcastService;
  @Mock
  private MenuService menuService;

  @Mock
  private Authentication authentication;

  @Mock
  private SecurityContext securityContext;

  @BeforeEach
  void setUp() {
    aweSessionDetails.setApplicationContext(applicationContext);
    lenient().when(applicationContext.getBean(AweSession.class)).thenReturn(aweSession);
  }

  @Test
  void onLoginSuccess() {
    SecurityContextHolder.setContext(securityContext);
    when(applicationContext.getBean(AweRequest.class)).thenReturn(aweRequest);
    aweSessionDetails.onLoginSuccess(new AweUserDetails());
    verify(aweSession, times(10)).setParameter(ArgumentMatchers.anyString(), ArgumentMatchers.any());
    verify(sessionService, times(1)).setSessionParameter(ArgumentMatchers.anyString(), ArgumentMatchers.any());
  }

  @Test
  void onLoginSuccessStoresEveryProfileOfTheUser() {
    SecurityContextHolder.setContext(securityContext);
    when(applicationContext.getBean(AweRequest.class)).thenReturn(aweRequest);
    aweSessionDetails.onLoginSuccess(new AweUserDetails()
      .setProfile("ADM")
      .setRestrictions("general")
      .setAdditionalProfiles(List.of(new UserProfile("OPE", "operator", "operator"))));
    verify(aweSession).setParameter(SESSION_PROFILE, "ADM");
    verify(aweSession).setParameter(SESSION_PROFILES, "ADM,OPE");
    verify(aweSession).setParameter(SESSION_RESTRICTION, "general");
    verify(aweSession).setParameter(SESSION_RESTRICTIONS, "general,operator");
    verify(aweSession, never()).setParameter(eq(SESSION_USER_RESTRICTION), any());
  }

  @Test
  void onLoginSuccessStoresTheRestrictionOfTheUser() {
    SecurityContextHolder.setContext(securityContext);
    when(applicationContext.getBean(AweRequest.class)).thenReturn(aweRequest);
    aweSessionDetails.onLoginSuccess(new AweUserDetails()
      .setProfile("ADM")
      .setRestrictions("own")
      .setUserRestriction("own"));
    verify(aweSession).setParameter(SESSION_RESTRICTION, "own");
    verify(aweSession).setParameter(SESSION_USER_RESTRICTION, "own");
  }


  @Test
  void onLoginSuccessLaunchesTheSessionParameterQueriesAsServer() throws Exception {
    SecurityContextHolder.setContext(securityContext);
    when(sessionConfigProperties.getParameter()).thenReturn(Map.of("module", "MyModule"));
    when(applicationContext.getBean(AweRequest.class)).thenReturn(aweRequest);
    DataList dataList = new DataList();
    dataList.addRow(Map.of("value", new CellData("onboarding")));
    when(queryService.launchPrivateQuery("MyModule", "1", "0")).thenReturn(new ServiceData().setDataList(dataList));

    aweSessionDetails.onLoginSuccess(new AweUserDetails());

    verify(sessionService).setSessionParameter("module", "onboarding");
    verify(queryService, never()).launchQuery("MyModule", "1", "0");
    verify(aweSession, never()).setParameter(eq(SESSION_FAILURE), any());
  }

  @Test
  void onLoginSuccessErrorSessionParameters() {
    SecurityContextHolder.setContext(securityContext);
    when(sessionConfigProperties.getParameter()).thenReturn(Stream.of(new String[][] {
            { "module", "MyModule" },
            { "site", "MySite" },
            { "database", "MyDB" },
    }).collect(Collectors.toMap(data -> data[0], data -> data[1])));
    when(applicationContext.getBean(AweRequest.class)).thenReturn(aweRequest);
    aweSessionDetails.onLoginSuccess(new AweUserDetails());
    verify(aweSession, times(3)).setParameter(eq(SESSION_FAILURE), any());
  }

  @Test
  void onLogoutSuccess() {
    when(aweSession.getUser()).thenReturn("user");
    when(aweSession.getSessionId()).thenReturn("session-id");
    when(connectionTracker.getUserConnectionsFromSession(ArgumentMatchers.anyString(), ArgumentMatchers.anyString())).thenReturn(Collections.emptySet());
    aweSessionDetails.onLogoutSuccess();
    verify(aweSession, times(12)).removeParameter(ArgumentMatchers.anyString());
    verify(aweSession).removeParameter(SESSION_USER_RESTRICTION);
  }

  @Test
  void theSsoLogoutRedirectUsesTheConfiguredPublicMenu() throws Exception {
    SecurityConfigProperties.Sso ssoConfig = mock(SecurityConfigProperties.Sso.class);
    when(securityConfigProperties.getSso()).thenReturn(ssoConfig);
    when(ssoConfig.isEnabled()).thenReturn(true);
    when(ssoConfig.isAutoLaunch()).thenReturn(true);
    // The public menu file is configurable (awe.application.files.menu-public)
    when(menuService.getPublicMenuId()).thenReturn("public-other");
    when(menuService.getMenu("public-other")).thenReturn(new Menu());

    ClientAction action = aweSessionDetails.createLogoutRedirectAction();

    assertThat(action.getTarget()).isEqualTo("logout-sso");
    verify(menuService).getMenu("public-other");
  }

  @Test
  void onLogoutSuccessCloseSessions() {
    // Mock SSO configuration to avoid NullPointerException
    SecurityConfigProperties.Sso ssoConfig = mock(SecurityConfigProperties.Sso.class);
    when(securityConfigProperties.getSso()).thenReturn(ssoConfig);
    when(ssoConfig.isEnabled()).thenReturn(false);

    when(applicationContext.getBean(AweRequest.class)).thenReturn(aweRequest);
    when(aweSession.getUser()).thenReturn("user");
    when(aweSession.getSessionId()).thenReturn("session-id");
    when(aweRequest.getToken()).thenReturn("3");
    when(connectionTracker.getUserConnectionsFromSession(ArgumentMatchers.anyString(), ArgumentMatchers.anyString())).thenReturn(Stream.of("1", "2", "3", null, "", "5").collect(Collectors.toSet()));
    aweSessionDetails.onLogoutSuccess();
    verify(clientTracker, times(1)).removeObservers();
    verify(aweSession, times(12)).removeParameter(ArgumentMatchers.anyString());
    verify(broadcastService, times(3)).broadcastMessageToUID(anyString(), any(ClientAction.class));
    verify(clientTracker, times(1)).removeObservers();
  }
}
