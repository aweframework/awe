package com.almis.awe.service;

import com.almis.awe.config.DatabaseConfigProperties;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.component.AweRequest;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.service.data.connector.maintain.MaintainLauncher;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Targets that only the server launches
 */
@ExtendWith(MockitoExtension.class)
class MaintainServiceTest {

  @InjectMocks
  private MaintainService maintainService;

  @Mock
  private MaintainLauncher maintainLauncher;

  @Mock
  private QueryUtil queryUtil;

  @Mock
  private DatabaseConfigProperties databaseConfigProperties;

  @Mock
  private ApplicationContext context;

  @Mock
  private AweElements elements;

  @Mock
  private AweRequest request;

  @BeforeEach
  void setUp() {
    maintainService.setApplicationContext(context);
    lenient().when(context.getBean(AweElements.class)).thenReturn(elements);
    lenient().when(context.getBean(AweRequest.class)).thenReturn(request);
    lenient().when(elements.getLocaleWithLanguage(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(0));
    lenient().when(elements.getLocaleWithLanguage(anyString(), any(), any(Object[].class))).thenAnswer(invocation -> invocation.getArgument(0));
  }

  @ParameterizedTest
  @ValueSource(strings = {"SndRep", "upsertUserAvatar", "insertUserAvatar", "updateUserAvatar"})
  void aClientDoesNotLaunchAServerTarget(String target) throws AWException {
    lenient().when(request.getTargetAction()).thenReturn(target);

    AWException refused = assertThrows(AWException.class, () -> maintainService.launchMaintainAction());
    assertEquals(MaintainService.ERROR_MESSAGE_LAUNCHING_UNAUTHORIZED_MAINTAIN, refused.getMessage());
    verify(elements, never()).getMaintain(anyString());

    // Java code is not refused: it looks for the target, which these elements do not have
    AWException notFound = assertThrows(AWException.class,
      () -> maintainService.launchMaintain(target, JsonNodeFactory.instance.objectNode()));
    assertEquals("ERROR_MESSAGE_MAINTAIN_NOT_FOUND", notFound.getMessage());
  }
}
