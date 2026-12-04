package com.ega.identity;

import com.ega.platform.EgaProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first (admin) user from EGA_ADMIN_EMAIL / EGA_ADMIN_INITIAL_PASSWORD, only when no user exists.
 * There is no default password in code. The admin must change the password at first login.
 */
@Component
class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final IdentityProperties props;
    private final EgaProperties ega;
    private final AuditLog audit;

    AdminBootstrap(UserRepository users, PasswordEncoder encoder, IdentityProperties props, EgaProperties ega,
                   AuditLog audit) {
        this.users = users;
        this.encoder = encoder;
        this.props = props;
        this.ega = ega;
        this.audit = audit;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        String email = props.adminEmail();
        String password = props.adminInitialPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("No users exist. Set EGA_ADMIN_EMAIL and EGA_ADMIN_INITIAL_PASSWORD to create the admin.");
            return;
        }
        if (!PasswordPolicy.isAcceptable(password)) {
            throw new IllegalStateException("EGA_ADMIN_INITIAL_PASSWORD must be "
                    + PasswordPolicy.MIN_LENGTH + ".." + PasswordPolicy.MAX_LENGTH + " characters");
        }
        long id = users.insert(email.trim(), encoder.encode(password), "Admin", Role.ADMIN, true);
        users.insertDefaultPreferences(id, ega.defaultTimezone());
        audit.record(id, "ADMIN_BOOTSTRAPPED", null, null);
        log.info("Bootstrap admin created; password change required at first login.");
    }
}
