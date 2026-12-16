package com.almis.awe.service.user;

import com.almis.awe.exception.AWException;
import com.almis.awe.model.component.AweElements;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;

/**
 * UsrUpd rejects a request without the status, profile, name or language of the user (#1062)
 */
@ExtendWith(MockitoExtension.class)
class AweUserDetailServiceUserUpdateTest {

  @InjectMocks
  AweUserDetailService userDetailService;
  @Mock
  ApplicationContext context;
  @Mock
  AweElements elements;

  @BeforeEach
  void setUp() {
    userDetailService.setApplicationContext(context);
    lenient().when(context.getBean(AweElements.class)).thenReturn(elements);
    lenient().when(elements.getLanguage()).thenReturn("en-GB");
    lenient().when(elements.getLocaleWithLanguage(anyString(), eq("en-GB"))).thenAnswer(invocation -> invocation.getArgument(0));
  }

  static Stream<Arguments> missingParameters() {
    return Stream.of(null, "", " ").flatMap(missing -> Stream.of(
      Arguments.of(missing, "1", "Name", "en-GB"),
      Arguments.of("1", missing, "Name", "en-GB"),
      Arguments.of("1", "1", missing, "en-GB"),
      Arguments.of("1", "1", "Name", missing)));
  }

  @ParameterizedTest(name = "status={0}, profile={1}, name={2}, language={3}")
  @MethodSource("missingParameters")
  void updateWithoutAMandatoryParameterIsRejected(String status, String profile, String name, String language) {
    assertThatThrownBy(() -> userDetailService.checkUserUpdate(status, profile, name, language))
      .isInstanceOfSatisfying(AWException.class, exception -> {
        assertThat(exception.getTitle()).isEqualTo("ERROR_TITLE_USER_REQUIRED_DATA");
        assertThat(exception.getMessage()).isEqualTo("ERROR_MESSAGE_USER_REQUIRED_DATA");
      });
  }

  @Test
  void inactiveUserWithEveryMandatoryParameterIsAccepted() throws AWException {
    assertThat(userDetailService.checkUserUpdate("0", "1", "Name", "en-GB")).isNotNull();
  }
}
