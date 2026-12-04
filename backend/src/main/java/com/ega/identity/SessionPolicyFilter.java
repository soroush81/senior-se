package com.ega.identity;

import java.io.IOException;
import java.time.Clock;
import java.util.Optional;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-request session rules for authenticated API calls:
 * <ul>
 *   <li>absolute session lifetime (default 14 days), on top of the idle timeout;</li>
 *   <li>a disabled or deleted user loses access immediately;</li>
 *   <li>while a password change is required, only profile, password change and logout are allowed.</li>
 * </ul>
 * Created in SecurityConfig (not a @Component) so that it runs only inside the security filter chain.
 */
class SessionPolicyFilter extends OncePerRequestFilter {

    private final UserRepository users;
    private final IdentityProperties props;
    private final Clock clock;

    SessionPolicyFilter(UserRepository users, IdentityProperties props, Clock clock) {
        this.users = users;
        this.props = props;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof EgaPrincipal principal)) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = request.getSession(false);
        boolean expired = session != null
                && clock.millis() - session.getCreationTime() > props.sessionAbsoluteTimeout().toMillis();
        Optional<UserAccount> account = users.findById(principal.userId());
        if (expired || account.isEmpty() || !account.get().active()) {
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return;
        }
        if (account.get().mustChangePassword() && !allowedDuringPasswordChange(request)) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write("""
                    {"type":"urn:ega:password-change-required","title":"Password change required","status":403}""");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean allowedDuringPasswordChange(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/api/v1/auth/") || uri.equals("/api/v1/me/password")
                || (uri.equals("/api/v1/me") && "GET".equals(request.getMethod()));
    }
}
