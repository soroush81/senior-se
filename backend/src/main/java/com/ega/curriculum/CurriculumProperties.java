package com.ega.curriculum;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param dir             directory holding curriculum.yaml (repo: curriculum/, image: /app/curriculum)
 * @param importOnStartup import (idempotently) when the app starts
 */
@ConfigurationProperties(prefix = "ega.curriculum")
public record CurriculumProperties(@DefaultValue("../curriculum") String dir,
                                   @DefaultValue("true") boolean importOnStartup) {

    /** Bound as a String: Spring's Path converter treats "../x" as a resource location, not a file path. */
    public Path path() {
        return Path.of(dir);
    }
}
