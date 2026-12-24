package com.almis.awe.rest.security;

import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.security.audit.SecurityAuditEventType;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.rest.dto.AweRestResponse;
import com.almis.awe.rest.dto.JwtTokenInfo;
import com.almis.awe.rest.dto.LoginRequest;
import com.almis.awe.rest.service.JWTTokenService;
import com.almis.awe.security.audit.SecurityAuditService;
import com.almis.awe.security.authentication.LocalLoginDisabledException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;

/**
 * Authentication filter to create JWT tokens
 */
@Slf4j
public class JWTAuthenticationFilter extends UsernamePasswordAuthenticationFilter {

  private SecurityAuditService securityAuditService = SecurityAuditService.disabled();

  /**
   * Record the issued tokens in the security audit
   *
   * @param securityAuditService Security audit service
   */
  public void setSecurityAuditService(SecurityAuditService securityAuditService) {
    this.securityAuditService = securityAuditService;
  }


  /**
   * Error code of an authentication rejected because the password has expired
   */
  public static final String PASSWORD_EXPIRED_CODE = "PASSWORD_EXPIRED";

  // Autowired
  private final ObjectMapper objectMapper;
  private final JWTTokenService jwtTokenService;
  private final AweElements elements;

  /**
   * Instantiates a new Jwt authentication filter.
   *  @param authenticationManager the authentication manager
   * @param objectMapper          the object mapper
   * @param jwtTokenService       JWT token service util
   */
  public JWTAuthenticationFilter(AuthenticationManager authenticationManager, ObjectMapper objectMapper, JWTTokenService jwtTokenService) {
    this(authenticationManager, objectMapper, jwtTokenService, null);
  }

  /**
   * Instantiates a new Jwt authentication filter.
   *
   * @param authenticationManager the authentication manager
   * @param objectMapper          the object mapper
   * @param jwtTokenService       JWT token service util
   * @param elements              AWE elements, used to localize the messages (English messages if null)
   */
  public JWTAuthenticationFilter(AuthenticationManager authenticationManager, ObjectMapper objectMapper, JWTTokenService jwtTokenService, AweElements elements) {
    super(authenticationManager);
    this.objectMapper = objectMapper;
    this.jwtTokenService = jwtTokenService;
    this.elements = elements;
    setFilterProcessesUrl("/api/authenticate");
  }

  @Override
  public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response) throws AuthenticationException {
    // Get user info from request
    try {
      LoginRequest loginRequest = objectMapper
        .readValue(request.getInputStream(), LoginRequest.class);

      return super.getAuthenticationManager().authenticate(
          new UsernamePasswordAuthenticationToken(
            loginRequest.getUsername(),
            loginRequest.getPassword(),
            new ArrayList<>())
        );
    } catch (JacksonException | IOException ex) {
      log.error("Error retrieving request input data", ex);
      throw new UsernameNotFoundException("There was a problem retrieving user credentials from request"); // NOSONAR java:S5804 unreadable request, no user was looked up
    }
  }

  @Override
  protected void successfulAuthentication(HttpServletRequest request, HttpServletResponse response,
                                          FilterChain chain,
                                          Authentication auth) throws IOException {
    // Provide JWT token
    JwtTokenInfo tokenInfo = jwtTokenService.generateToken(auth, response);
    securityAuditService.success(SecurityAuditEventType.TOKEN_ISSUED, auth.getName(), null);
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");
    response.getWriter().write(objectMapper.writeValueAsString(tokenInfo));
    response.getWriter().flush();
  }

  @Override
  protected void unsuccessfulAuthentication(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) throws IOException {

    log.warn("[awe-rest] [/api/authenticate] Unsuccessful authentication in: " + exception.getMessage());

    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setStatus(HttpStatus.UNAUTHORIZED.value());

    AweRestResponse authenticationError = new AweRestResponse();
    authenticationError.setType(AnswerType.ERROR);
    authenticationError.setTitle("Unauthorized");

    if (exception instanceof CredentialsExpiredException) {
      // The password was verified: tell the client apart from invalid credentials
      authenticationError.setMessage(getExpiredPasswordMessage());
      authenticationError.setCode(PASSWORD_EXPIRED_CODE);
    } else if (exception instanceof BadCredentialsException || exception instanceof UsernameNotFoundException
      || exception instanceof AccountStatusException) {
      // The same answer for an unknown, locked or disabled user: it must not tell whether the user exists
      authenticationError.setMessage(LocalLoginDisabledException.BAD_CREDENTIALS_MESSAGE);
    }
    response.getWriter().write(objectMapper.writeValueAsString(authenticationError));
  }

  private String getExpiredPasswordMessage() {
    String message = null;
    if (elements != null) {
      try {
        message = elements.getLocale("ERROR_MESSAGE_EXPIRED_PASSWORD");
      } catch (RuntimeException exc) {
        log.debug("[awe-rest] Expired password message could not be localized", exc);
      }
    }
    return message == null || "ERROR_MESSAGE_EXPIRED_PASSWORD".equals(message) ? "Your password has expired" : message;
  }
}
