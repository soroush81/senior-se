package com.ega.curriculum;

import java.nio.file.Files;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Imports the syllabus at startup. Idempotent; invalid content stops the app (better than serving it). */
@Component
class CurriculumStartupImport implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CurriculumStartupImport.class);

    private final CurriculumImporter importer;
    private final CurriculumProperties props;

    CurriculumStartupImport(CurriculumImporter importer, CurriculumProperties props) {
        this.importer = importer;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!props.importOnStartup()) {
            return;
        }
        if (!Files.isRegularFile(props.path().resolve("curriculum.yaml"))) {
            log.warn("No curriculum.yaml in {}; skipping curriculum import", props.path().toAbsolutePath());
            return;
        }
        var result = importer.importFrom(props.path());
        log.info("Curriculum {}: {}", result.version(), result.outcome());
    }
}
