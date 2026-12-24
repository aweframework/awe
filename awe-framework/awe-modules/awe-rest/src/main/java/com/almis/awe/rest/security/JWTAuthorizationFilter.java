package com.almis.awe.rest.security;

import com.almis.awe.model.component.AweUserDetails;
import com.almis.awe.model.security.audit.SecurityAuditCause;
import com.almis.awe.model.security.audit.SecurityAuditEventType;
import com.almis.awe.rest.service.JWTTokenService;
import com.almis.awe.security.audit.SecurityAuditService;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import java.io.IOException;
import java.util.ArrayList;

/**
 * JWT Authorization filter. Used to filter awe-rest api end points
 */
public class JWTAuthorizationFilter extends BasicAuthenticationFilter {

  // Autowired
  private final UserDetailsService userDetailsService;
  private final JWTTokenService jwtTokenService;
  private SecurityAuditService securityAuditService = SecurityAuditService.disabled();

  /**
   * JWTAuthorizationFilter constructor
   *
   * @param authenticationManager Authentication manager
   * @param userDetailsService  UserDetail service
   * @param jwtTokenService       JWT token service
   */
  public JWTAuthorizationFilter(AuthenticationManager authenticationManager, UserDetailsService userDetailsService, JWTTokenService jwtTokenService) {
    super(authenticationManager);
    this.userDetailsService = userDetailsService;
    this.jwtTokenService = jwtTokenService;
  }

  /**
   * Record the refused tokens in the security audit
   *
   * @param securityAuditService Security audit service
   */
  public void setSecurityAuditService(SecurityAuditService securityAuditService) {
    this.securityAuditService = securityAuditService;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
          throws IOException, ServletException {
    String header = request.getHeader(jwtTokenService.getAuthorizationHeader());
    if (header == null || !header.startsWith(jwtTokenService.getPrefix())) {
      chain.doFilter(request, response);
      return;
    }
    UsernamePasswordAuthenticationToken authentication = getAuthentication(request);
    SecurityContextHolder.getContext().setAuthentication(authentication);
    chain.doFilter(request, response);
  }

  private UsernamePasswordAuthenticationToken getAuthentication(HttpServletRequest request) {
    UsernamePasswordAuthenticationToken authenticationToken = null;
    // Verify token and extract user
    try {
      String authorizationHeader = request.getHeader(jwtTokenService.getAuthorizationHeader());
      if (authorizationHeader != null) {
        String token = jwtTokenService.extractToken(authorizationHeader);
        DecodedJWT decodedJWT = jwtTokenService.verifyToken(token);
        if (decodedJWT != null) {
          authenticationToken = authenticateUser(decodedJWT.getSubject());
        }
      }

    } catch (JWTVerificationException ex) {
      //Invalid token
      logger.debug("Invalid JWT token", ex);
      securityAuditService.failure(SecurityAuditEventType.TOKEN_REJECTED, null,
        ex instanceof TokenExpiredException ? SecurityAuditCause.TOKEN_EXPIRED : SecurityAuditCause.INVALID_TOKEN, null);
      return null;
    }
    return authenticationToken;
  }

  /**
   * Authenticate the user of a verified token. The token is valid until it expires, but the user may have been locked,
   * disabled or deleted since
   *
   * @param username User of the token
   * @return Authentication, null when the user is refused
   */
  private UsernamePasswordAuthenticationToken authenticateUser(String username) {
    AweUserDetails userDetails;
    try {
      userDetails = (AweUserDetails) userDetailsService.loadUserByUsername(username);
    } catch (UsernameNotFoundException ex) {
      logger.debug("The user of the JWT token was not found", ex);
      return rejectUser(username, SecurityAuditCause.INVALID_TOKEN);
    }
    if (!userDetails.isAccountNonLocked()) {
      return rejectUser(username, SecurityAuditCause.LOCKED);
    }
    if (!userDetails.isEnabled()) {
      return rejectUser(username, SecurityAuditCause.DISABLED);
    }
    // One role per profile of the user (main and additional), as in a web session
    return new UsernamePasswordAuthenticationToken(userDetails, null,
      userDetails.getAuthorities() == null ? new ArrayList<>() : userDetails.getAuthorities());
  }

  private UsernamePasswordAuthenticationToken rejectUser(String username, SecurityAuditCause cause) {
    securityAuditService.failure(SecurityAuditEventType.TOKEN_REJECTED, username, cause, null);
    return null;
  }
}
