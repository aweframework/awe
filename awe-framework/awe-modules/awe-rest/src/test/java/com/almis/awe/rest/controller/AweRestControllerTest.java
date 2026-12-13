package com.almis.awe.rest.controller;

import com.almis.awe.model.component.AweRequest;
import com.almis.awe.rest.dto.LoginRequest;
import com.almis.awe.rest.service.JWTTokenService;
import com.almis.awe.service.MaintainService;
import com.almis.awe.service.QueryService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AweRestControllerTest {

  @ParameterizedTest
  @CsvSource(value = {"NULL, password", "user, NULL"}, nullValues = "NULL")
  void aLoginWithoutUsernameOrPasswordIsRejectedBeforeReadingTheToken(String username, String password) {
    JWTTokenService jwtTokenService = mock(JWTTokenService.class);
    AweRestController controller = new AweRestController(mock(QueryService.class), mock(MaintainService.class),
      mock(AweRequest.class), jwtTokenService, mock(ObjectMapper.class));
    LoginRequest loginRequest = new LoginRequest().setUsername(username).setPassword(password);

    assertThatThrownBy(() -> controller.authenticate(loginRequest, mock(HttpServletResponse.class)))
      .isExactlyInstanceOf(IllegalArgumentException.class)
      .hasMessage(null);
    verifyNoInteractions(jwtTokenService);
  }
}
