package com.ega.curriculum;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

/** Reads curriculum.yaml and the files it lists. Paths outside the curriculum directory are refused. */
final class CurriculumLoader {

    private static final YAMLMapper YAML = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .build();

    private CurriculumLoader() {
    }

    static LoadedCurriculum load(Path dir) {
        Path root = dir.toAbsolutePath().normalize();
        MessageDigest digest = sha256();
        SyllabusModel.Manifest manifest = read(root, "curriculum.yaml", SyllabusModel.Manifest.class, digest);
        if (manifest.months() == null || manifest.topics() == null) {
            throw new CurriculumException(List.of("curriculum.yaml: 'months' and 'topics' are required"));
        }
        List<SyllabusModel.Month> months = new ArrayList<>();
        for (String file : manifest.months()) {
            months.add(read(root, file, SyllabusModel.Month.class, digest));
        }
        SyllabusModel.TopicsFile topics = read(root, manifest.topics(), SyllabusModel.TopicsFile.class, digest);
        return new LoadedCurriculum(manifest, months, topics.topics() == null ? List.of() : topics.topics(),
                HexFormat.of().formatHex(digest.digest()));
    }

    private static <T> T read(Path root, String relative, Class<T> type, MessageDigest digest) {
        Path file = root.resolve(relative).normalize();
        if (!file.startsWith(root)) {
            throw new CurriculumException(List.of(relative + ": path leaves the curriculum directory"));
        }
        try {
            byte[] bytes = Files.readAllBytes(file);
            digest.update(relative.getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(bytes);
            digest.update((byte) 0);
            return YAML.readValue(bytes, type);
        } catch (IOException e) {
            throw new CurriculumException(List.of(relative + ": cannot read (" + e.getMessage() + ")"));
        } catch (JacksonException e) {
            throw new CurriculumException(List.of(relative + ": " + e.getOriginalMessage()));
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
