package com.almis.awe.rest.security;

import com.almis.awe.model.component.AweUserDetails;
import com.almis.awe.rest.service.JWTTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.Duration;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JWTAuthorizationFilterTest {

  private static final String HEADER = "Authorization";
  private static final String PREFIX = "Bearer";

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  /**
   * A token is valid until it expires, but its user may have been locked, disabled or deleted after it was issued
   */
  @ParameterizedTest
  @CsvSource({"active, true", "locked, false", "disabled, false", "deleted, false"})
  void aTokenAuthenticatesOnlyAUserThatCanLogIn(String state, boolean authenticated) throws Exception {
    UserDetailsService userDetailsService = username -> {
      if ("deleted".equals(state)) {
        throw new UsernameNotFoundException(username);
      }
      return new AweUserDetails().setUsername(username)
        .setAccountNonLocked(!"locked".equals(state))
        .setEnabled(!"disabled".equals(state));
    };
    JWTTokenService tokenService = new JWTTokenService(HEADER, PREFIX, "test-secret", "awe", Duration.ofMinutes(5));
    Authentication login = mock(Authentication.class);
    when(login.getPrincipal()).thenReturn(new User("test", "secret", Collections.emptyList()));
    String token = tokenService.generateToken(login, mock(HttpServletResponse.class)).getToken();
    HttpServletRequest request = mock(HttpServletRequest.class);
    when(request.getHeader(HEADER)).thenReturn(PREFIX + " " + token);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);

    new JWTAuthorizationFilter(mock(AuthenticationManager.class), userDetailsService, tokenService)
      .doFilterInternal(request, response, chain);

    assertThat(SecurityContextHolder.getContext().getAuthentication() != null).isEqualTo(authenticated);
    verify(chain).doFilter(request, response);
  }
}
