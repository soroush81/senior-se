package com.ega.identity;

import java.net.URI;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 1024) String password) {
        @Override
        public String toString() {
            return "LoginRequest[email=" + email + "]";
        }
    }

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final LoginAttemptLimiter limiter;
    private final AuditLog audit;
    private final SecurityContextHolderStrategy holder = SecurityContextHolder.getContextHolderStrategy();
    private final ChangeSessionIdAuthenticationStrategy sessionFixation = new ChangeSessionIdAuthenticationStrategy();
    // Same settings as csrf.spa(): the cookie repository is stateless, so this instance sees the same token.
    private final CsrfAuthenticationStrategy csrfRotation =
            new CsrfAuthenticationStrategy(CookieCsrfTokenRepository.withHttpOnlyFalse());

    AuthController(AuthenticationManager authenticationManager, SecurityContextRepository contextRepository,
                   LoginAttemptLimiter limiter, AuditLog audit) {
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.limiter = limiter;
        this.audit = audit;
    }

    /** Makes sure the XSRF-TOKEN cookie is set; the SPA calls this on start and after login/logout. */
    @GetMapping("/csrf")
    ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken(); // loading the deferred token writes the cookie
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request,
                            HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        var blocked = limiter.blockedFor(body.email(), ip);
        if (blocked.isPresent()) {
            audit.record(null, "LOGIN_RATE_LIMITED", request, Map.of("emailDomain", domain(body.email())));
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed logins. Try again later.");
            problem.setType(URI.create("urn:ega:login-rate-limited"));
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(blocked.get())).body(problem);
        }
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(body.email().trim(), body.password()));
        } catch (AuthenticationException e) {
            limiter.recordFailure(body.email(), ip);
            audit.record(null, "LOGIN_FAILED", request, Map.of("emailDomain", domain(body.email())));
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                    "Email or password is incorrect.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
        }
        limiter.recordSuccess(body.email(), ip);
        sessionFixation.onAuthentication(authentication, request, response);
        csrfRotation.onAuthentication(authentication, request, response);
        SecurityContext context = holder.createEmptyContext();
        context.setAuthentication(authentication);
        holder.setContext(context);
        contextRepository.saveContext(context, request, response);
        EgaPrincipal principal = (EgaPrincipal) authentication.getPrincipal();
        audit.record(principal.userId(), "LOGIN_SUCCEEDED", request, null);
        return ResponseEntity.noContent().build();
    }

    /** Only the domain is audited for failed logins, so typos of the password field never end up in logs. */
    private static String domain(String email) {
        int at = email.lastIndexOf('@');
        return at < 0 ? "?" : email.substring(at + 1).toLowerCase(java.util.Locale.ROOT);
    }
}
