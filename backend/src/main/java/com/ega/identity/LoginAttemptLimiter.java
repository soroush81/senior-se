package com.ega.identity;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Login brute-force protection: after N failures within the window for an account OR an IP, further
 * attempts are refused until the oldest counted failure leaves the window. In-memory: correct for the
 * single-instance deployment (ADR-0003); state resets on restart.
 */
@Component
class LoginAttemptLimiter {

    private final Clock clock;
    private final IdentityProperties props;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    LoginAttemptLimiter(Clock clock, IdentityProperties props) {
        this.clock = clock;
        this.props = props;
    }

    /** @return seconds until a new attempt is allowed, if blocked. */
    Optional<Long> blockedFor(String email, String ip) {
        Instant now = clock.instant();
        long wait = Math.max(waitSeconds(accountKey(email), now), waitSeconds(ipKey(ip), now));
        return wait > 0 ? Optional.of(wait) : Optional.empty();
    }

    void recordFailure(String email, String ip) {
        Instant now = clock.instant();
        for (String key : new String[] {accountKey(email), ipKey(ip)}) {
            failures.compute(key, (k, q) -> {
                Deque<Instant> deque = q == null ? new ArrayDeque<>() : q;
                prune(deque, now);
                deque.addLast(now);
                return deque;
            });
        }
    }

    void recordSuccess(String email, String ip) {
        failures.remove(accountKey(email));
        failures.remove(ipKey(ip));
    }

    private long waitSeconds(String key, Instant now) {
        Deque<Instant> deque = failures.get(key);
        if (deque == null) {
            return 0;
        }
        synchronized (deque) {
            prune(deque, now);
            if (deque.size() < props.loginMaxFailures()) {
                return 0;
            }
            Instant unlock = deque.peekFirst().plus(props.loginFailureWindow());
            return Math.max(1, unlock.getEpochSecond() - now.getEpochSecond());
        }
    }

    private void prune(Deque<Instant> deque, Instant now) {
        Instant cutoff = now.minus(props.loginFailureWindow());
        while (!deque.isEmpty() && !deque.peekFirst().isAfter(cutoff)) {
            deque.pollFirst();
        }
    }

    private static String accountKey(String email) {
        return "account:" + (email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
    }

    private static String ipKey(String ip) {
        return "ip:" + ip;
    }
}
