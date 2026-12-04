package com.ega.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.ega.MutableClock;
import com.ega.TestBrowser;
import com.ega.TestcontainersConfig;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Acceptance criteria AC-1.1 .. AC-1.4 against the real app (HTTP, PostgreSQL, JDBC sessions). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "ega.identity.admin-email=admin@example.test",
        "ega.identity.admin-initial-password=initial-pass-123",
        "server.forward-headers-strategy=native"
})
@Import({TestcontainersConfig.class, IdentityIT.ClockConfig.class})
class IdentityIT {

    static final String ADMIN = "admin@example.test";
    static final String INITIAL = "initial-pass-123";
    static final String CHANGED = "a-new-long-password-456";

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    Clock clock;

    @Autowired
    org.springframework.security.crypto.password.PasswordEncoder encoder;

    /** Each test starts from: admin exists, still has the initial password and must change it. */
    @BeforeEach
    void resetAdmin() {
        jdbc.sql("UPDATE identity.users SET password_hash = :h, must_change_password = true WHERE email = :e")
                .param("h", encoder.encode(INITIAL)).param("e", ADMIN).update();
        jdbc.sql("DELETE FROM identity.users WHERE email <> :e").param("e", ADMIN).update();
    }

    TestBrowser browser(String ip) {
        return new TestBrowser(port).from(ip);
    }

    // AC-1.1
    @Test
    void adminIsBootstrappedOnceFromEnvAndMustChangePassword() {
        assertThat(jdbc.sql("SELECT count(*) FROM identity.users WHERE email = :e AND role = 'ADMIN'")
                .param("e", ADMIN).query(Long.class).single()).isEqualTo(1);
        String hash = jdbc.sql("SELECT password_hash FROM identity.users WHERE email = :e")
                .param("e", ADMIN).query(String.class).single();
        assertThat(hash).startsWith("$argon2id$").doesNotContain(INITIAL);

        TestBrowser b = browser("198.51.100.1");
        assertThat(b.login(ADMIN, INITIAL).statusCode()).isEqualTo(204);
        HttpResponse<String> me = b.get("/api/v1/me");
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.body()).contains("\"mustChangePassword\":true").contains("\"timezone\":\"Europe/Amsterdam\"");
        // Other API calls are blocked until the password is changed.
        assertThat(b.patchWithCsrf("/api/v1/me", "{\"theme\":\"dark\"}").statusCode()).isEqualTo(403);

        assertThat(b.postWithCsrf("/api/v1/me/password",
                "{\"currentPassword\":\"" + INITIAL + "\",\"newPassword\":\"short\"}").statusCode()).isEqualTo(400);
        assertThat(b.postWithCsrf("/api/v1/me/password",
                "{\"currentPassword\":\"" + INITIAL + "\",\"newPassword\":\"" + CHANGED + "\"}").statusCode())
                .isEqualTo(204);
        assertThat(b.patchWithCsrf("/api/v1/me", "{\"theme\":\"dark\",\"curriculumStartDate\":\"2026-12-05\"}")
                .body()).contains("\"theme\":\"dark\"").contains("\"curriculumStartDate\":\"2026-12-05\"");
        assertThat(auditCount("PASSWORD_CHANGED")).isPositive();
        assertThat(auditCount("PROFILE_UPDATED")).isPositive();
    }

    // AC-1.2
    @Test
    void fiveWrongPasswordsLockTheAccountFor15Minutes() {
        TestBrowser b = browser("198.51.100.2");
        for (int i = 0; i < 5; i++) {
            assertThat(b.login(ADMIN, "wrong-password-" + i).statusCode()).isEqualTo(401);
        }
        // Locked, even with the right password, and from another IP (per-account limit).
        HttpResponse<String> locked = browser("198.51.100.3").login(ADMIN, INITIAL);
        assertThat(locked.statusCode()).isEqualTo(429);
        assertThat(locked.headers().firstValue("Retry-After")).isPresent();
        assertThat(auditCount("LOGIN_FAILED")).isGreaterThanOrEqualTo(5);
        assertThat(auditCount("LOGIN_RATE_LIMITED")).isPositive();

        ((MutableClock) clock).advance(Duration.ofMinutes(15).plusSeconds(1));
        assertThat(browser("198.51.100.3").login(ADMIN, INITIAL).statusCode()).isEqualTo(204);
        assertThat(auditCount("LOGIN_SUCCEEDED")).isPositive();
    }

    // AC-1.2 (per IP: guessing many accounts from one IP)
    @Test
    void fiveFailuresFromOneIpBlockThatIp() {
        TestBrowser attacker = browser("198.51.100.4");
        for (int i = 0; i < 5; i++) {
            attacker.login("nobody" + i + "@example.test", "whatever-password");
        }
        assertThat(attacker.login(ADMIN, INITIAL).statusCode()).isEqualTo(429);
        assertThat(browser("198.51.100.5").login(ADMIN, INITIAL).statusCode()).isEqualTo(204);
        ((MutableClock) clock).advance(Duration.ofMinutes(16)); // leave no lock behind for other tests
    }

    // AC-1.3
    @Test
    void sessionCookieFlagsAndCsrf() {
        TestBrowser b = browser("198.51.100.6");
        String token = b.csrf();
        assertThat(token).isNotBlank();
        // Login without the CSRF header is refused.
        assertThat(b.post("/api/v1/auth/login", "{\"email\":\"" + ADMIN + "\",\"password\":\"" + INITIAL + "\"}")
                .statusCode()).isEqualTo(403);

        HttpResponse<String> login = b.login(ADMIN, INITIAL);
        assertThat(login.statusCode()).isEqualTo(204);
        String setCookie = login.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("EGA_SESSION=")).findFirst().orElseThrow();
        assertThat(setCookie).contains("HttpOnly").containsIgnoringCase("SameSite=Lax");
        assertThat(jdbc.sql("SELECT count(*) FROM spring_session WHERE principal_name = :e")
                .param("e", ADMIN).query(Long.class).single()).isPositive();

        // State-changing request without CSRF token → 403; logout with token → 204, then 401.
        assertThat(b.post("/api/v1/me/password", "{}").statusCode()).isEqualTo(403);
        assertThat(b.postWithCsrf("/api/v1/auth/logout", "").statusCode()).isEqualTo(204);
        assertThat(b.get("/api/v1/me").statusCode()).isEqualTo(401);
    }

    // AC-1.3 (security headers)
    @Test
    void securityHeadersOnPages() {
        HttpResponse<String> page = browser("198.51.100.7").get("/api/v1/system/info");
        assertThat(page.headers().firstValue("Content-Security-Policy").orElseThrow())
                .contains("default-src 'self'").contains("frame-ancestors 'none'");
        assertThat(page.headers().firstValue("X-Content-Type-Options")).hasValue("nosniff");
        assertThat(page.headers().firstValue("Referrer-Policy")).hasValue("same-origin");
    }

    // AC-1.4
    @Test
    void unauthenticatedApiCallsGet401() {
        TestBrowser b = browser("198.51.100.8");
        assertThat(b.get("/api/v1/me").statusCode()).isEqualTo(401);
        assertThat(b.get("/actuator/health").statusCode()).isEqualTo(200);
        assertThat(b.get("/api/v1/system/info").statusCode()).isEqualTo(200);
    }

    @Test
    void sessionEndsAfterAbsoluteLifetime() {
        TestBrowser b = browser("198.51.100.9");
        assertThat(b.login(ADMIN, INITIAL).statusCode()).isEqualTo(204);
        assertThat(b.get("/api/v1/me").statusCode()).isEqualTo(200);
        // The absolute timeout compares the session creation time with the app clock.
        ((MutableClock) clock).advance(Duration.ofDays(14).plusMinutes(1));
        assertThat(b.get("/api/v1/me").statusCode()).isEqualTo(401);
    }

    @Test
    void invalidPreferencesAreRejected() {
        TestBrowser b = browser("198.51.100.10");
        b.login(ADMIN, INITIAL);
        b.postWithCsrf("/api/v1/me/password",
                "{\"currentPassword\":\"" + INITIAL + "\",\"newPassword\":\"" + CHANGED + "\"}");
        assertThat(b.patchWithCsrf("/api/v1/me", "{\"timezone\":\"Mars/Olympus\"}").statusCode()).isEqualTo(400);
        assertThat(b.patchWithCsrf("/api/v1/me", "{\"dailyMinutes\":5}").statusCode()).isEqualTo(400);
        assertThat(b.patchWithCsrf("/api/v1/me", "{\"theme\":\"neon\"}").statusCode()).isEqualTo(400);
    }

    private long auditCount(String action) {
        return jdbc.sql("SELECT count(*) FROM identity.audit_log WHERE action = :a")
                .param("a", action).query(Long.class).single();
    }
}
