package com.ega.identity;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param adminEmail             bootstrap admin email (env only; used once, when no user exists)
 * @param adminInitialPassword   bootstrap admin password (env only; must be changed at first login)
 * @param loginMaxFailures       failed logins allowed per window (per account and per IP)
 * @param loginFailureWindow     window and lock duration for failed logins
 * @param sessionAbsoluteTimeout session lifetime regardless of activity
 */
@ConfigurationProperties(prefix = "ega.identity")
public record IdentityProperties(
        String adminEmail,
        String adminInitialPassword,
        @DefaultValue("5") int loginMaxFailures,
        @DefaultValue("15m") Duration loginFailureWindow,
        @DefaultValue("14d") Duration sessionAbsoluteTimeout) {

    @Override
    public String toString() { // never print the password
        return "IdentityProperties[adminEmail=" + adminEmail + ", loginMaxFailures=" + loginMaxFailures
                + ", loginFailureWindow=" + loginFailureWindow + "]";
    }
}
