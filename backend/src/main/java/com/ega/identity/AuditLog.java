package com.ega.identity;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Append-only audit log. IP and user agent are stored only as HMAC-SHA256 with a random per-installation key,
 * so they can be compared ("same IP as before?") but not reversed. Callers must never pass secrets in details.
 */
@Component
public class AuditLog {

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private volatile byte[] hashKey;

    AuditLog(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void record(Long userId, String action, HttpServletRequest request, Map<String, ?> details) {
        String ip = request == null ? null : hash(request.getRemoteAddr());
        String ua = request == null ? null : hash(request.getHeader("User-Agent"));
        jdbc.sql("""
                INSERT INTO identity.audit_log (user_id, action, ip_hash, user_agent_hash, details)
                VALUES (:userId, :action, :ip, :ua, CAST(:details AS jsonb))""")
                .param("userId", userId).param("action", action).param("ip", ip).param("ua", ua)
                .param("details", details == null || details.isEmpty() ? null : json.writeValueAsString(details))
                .update();
    }

    private String hash(String value) {
        if (value == null) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key(), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)), 0, 16);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private byte[] key() {
        byte[] k = hashKey;
        if (k == null) {
            byte[] fresh = new byte[32];
            new SecureRandom().nextBytes(fresh);
            jdbc.sql("INSERT INTO identity.installation_keys (name, key_bytes) VALUES ('audit-hmac', :k) "
                    + "ON CONFLICT (name) DO NOTHING").param("k", fresh).update();
            k = jdbc.sql("SELECT key_bytes FROM identity.installation_keys WHERE name = 'audit-hmac'")
                    .query(byte[].class).single();
            hashKey = k;
        }
        return k;
    }
}
