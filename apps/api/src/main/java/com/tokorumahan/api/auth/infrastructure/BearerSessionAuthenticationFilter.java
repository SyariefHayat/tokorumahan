package com.tokorumahan.api.auth.infrastructure;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.application.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filter autentikasi Bearer token berbasis sesi server.
 * Menegakkan HTTP 423 SESSION_LOCKED saat sesi terkunci untuk semua endpoint
 * selain /api/v1/auth/unlock dan /api/v1/auth/logout (CON-10, CON-11).
 */
public class BearerSessionAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String SESSION_LOCKED_BODY =
            "{\"error\":{\"code\":\"SESSION_LOCKED\",\"message\":\"Sesi terkunci. Masukkan PIN untuk melanjutkan.\"}}";

    private final AuthService authService;

    public BearerSessionAuthenticationFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String rawToken = header.substring(BEARER_PREFIX.length()).trim();
        if (rawToken.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        Optional<AuthenticatedSession> maybeSession = authService.resolveSession(rawToken);
        if (maybeSession.isEmpty()) {
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        AuthenticatedSession session = maybeSession.get();
        boolean allowedWhileLocked = isAllowedWhileLocked(request);

        if (session.locked() && !allowedWhileLocked) {
            SecurityContextHolder.clearContext();
            response.setStatus(HttpStatus.LOCKED.value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(SESSION_LOCKED_BODY);
            return;
        }

        if (!session.locked() && !isLogoutRequest(request)) {
            authService.touchActiveSession(session.sessionId());
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                session,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + session.role().toUpperCase(Locale.ROOT))));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    private static boolean isAllowedWhileLocked(HttpServletRequest request) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return false;
        }
        String path = request.getRequestURI();
        return "/api/v1/auth/unlock".equals(path) || "/api/v1/auth/logout".equals(path);
    }

    private static boolean isLogoutRequest(HttpServletRequest request) {
        return HttpMethod.POST.matches(request.getMethod())
                && "/api/v1/auth/logout".equals(request.getRequestURI());
    }
}
