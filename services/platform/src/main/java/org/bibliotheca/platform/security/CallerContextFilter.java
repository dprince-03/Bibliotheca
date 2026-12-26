package org.bibliotheca.platform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/** Sets the {@link CallerContext} from the verified token for the rest of the request. */
final class CallerContextFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (!(auth instanceof JwtAuthenticationToken token)) {
      chain.doFilter(request, response);
      return;
    }
    Caller caller =
        Caller.account(
            TokenClaims.accountId(token.getToken()),
            TokenClaims.tenantId(token.getToken()).orElse(null));
    try (CallerContext.Scope ignored = CallerContext.open(caller)) {
      chain.doFilter(request, response);
    }
  }
}
