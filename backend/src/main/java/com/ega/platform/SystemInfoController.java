package com.ega.platform;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.springframework.boot.info.BuildProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Small, non-sensitive status endpoint the web shell uses to show that the backend is reachable. */
@RestController
@RequestMapping("/api/v1/system")
class SystemInfoController {

    private final Clock clock;
    private final ZoneId defaultZone;
    private final EgaProperties properties;
    private final String version;

    SystemInfoController(Clock clock, ZoneId defaultZone, EgaProperties properties,
                         ObjectProvider<BuildProperties> buildProperties) {
        this.clock = clock;
        this.defaultZone = defaultZone;
        this.properties = properties;
        BuildProperties build = buildProperties.getIfAvailable();
        this.version = build != null ? build.getVersion() : "dev";
    }

    @GetMapping("/info")
    SystemInfo info() {
        Instant now = clock.instant();
        return new SystemInfo("Engineering Growth Academy", version, now,
                defaultZone.getId(), now.atZone(defaultZone).toLocalDateTime().toString(),
                properties.aiProvider());
    }

    record SystemInfo(String name, String version, Instant serverTimeUtc,
                      String defaultTimezone, String localTimeInDefaultZone, String aiProvider) {
    }
}
