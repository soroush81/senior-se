package com.ega.platform;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class PlatformConfig {

    /** Single source of "now" for the whole app, always UTC; tests replace it with a fixed clock. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /** Fails fast at startup if the configured default timezone is not a valid IANA zone. */
    @Bean
    ZoneId defaultZone(EgaProperties properties) {
        return ZoneId.of(properties.defaultTimezone());
    }
}
