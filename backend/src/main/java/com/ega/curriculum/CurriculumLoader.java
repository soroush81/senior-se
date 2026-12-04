package com.ega.curriculum;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * Reads curriculum.yaml, the files it lists and every lesson (plus its code files) that a session links to.
 * Paths outside the curriculum directory are refused. The checksum covers every byte read, so any edit to a
 * lesson or its code changes it.
 */
final class CurriculumLoader {

    private static final YAMLMapper YAML = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .build();
    static final Pattern LESSON_REF = Pattern.compile("m\\d{2}/w\\d{2}/d\\d{2}-[a-z0-9-]+");
    private static final Pattern FRONT_MATTER = Pattern.compile("\\A---\\R(.*?)\\R---\\R", Pattern.DOTALL);

    private CurriculumLoader() {
    }

    static LoadedCurriculum load(Path dir) {
        Path root = dir.toAbsolutePath().normalize();
        MessageDigest digest = sha256();
        SyllabusModel.Manifest manifest = read(root, "curriculum.yaml", SyllabusModel.Manifest.class, digest);
        if (manifest.months() == null || manifest.topics() == null || manifest.sources() == null) {
            throw new CurriculumException(List.of("curriculum.yaml: 'months', 'topics' and 'sources' are required"));
        }
        List<SyllabusModel.Month> months = new ArrayList<>();
        for (String file : manifest.months()) {
            months.add(read(root, file, SyllabusModel.Month.class, digest));
        }
        SyllabusModel.TopicsFile topics = read(root, manifest.topics(), SyllabusModel.TopicsFile.class, digest);
        SyllabusModel.SourcesFile sources = read(root, manifest.sources(), SyllabusModel.SourcesFile.class, digest);

        Map<String, LessonFile> lessons = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (SyllabusModel.Month m : months) {
            for (SyllabusModel.Week w : m.weeks() == null ? List.<SyllabusModel.Week>of() : m.weeks()) {
                for (SyllabusModel.Session s : w.sessions() == null ? List.<SyllabusModel.Session>of() : w.sessions()) {
                    if (s.lesson() == null || lessons.containsKey(s.lesson())) {
                        continue;
                    }
                    if (!LESSON_REF.matcher(s.lesson()).matches()) {
                        problems.add("week " + w.week() + " day " + s.day()
                                + ": lesson ref must look like m01/w01/d01-slug, was " + s.lesson());
                        continue;
                    }
                    loadLesson(root, s.lesson(), digest, problems).ifPresent(l -> lessons.put(l.ref(), l));
                }
            }
        }
        return new LoadedCurriculum(manifest, months, topics.topics() == null ? List.of() : topics.topics(),
                new LinkedHashSet<>(sources.hosts() == null ? List.of() : sources.hosts()), lessons, problems,
                HexFormat.of().formatHex(digest.digest()));
    }

    private static java.util.Optional<LessonFile> loadLesson(Path root, String ref, MessageDigest digest,
                                                             List<String> problems) {
        String mdPath = "lessons/" + ref + ".md";
        String text;
        try {
            text = new String(readBytes(root, mdPath, digest), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            problems.add("lesson file not found: " + ref + ".md");
            return java.util.Optional.empty();
        }
        var fm = FRONT_MATTER.matcher(text);
        if (!fm.find()) {
            problems.add(mdPath + ": missing YAML front matter (--- ... ---)");
            return java.util.Optional.empty();
        }
        SyllabusModel.LessonMeta meta;
        try {
            meta = YAML.readValue(fm.group(1), SyllabusModel.LessonMeta.class);
        } catch (JacksonException e) {
            problems.add(mdPath + ": front matter: " + e.getOriginalMessage());
            return java.util.Optional.empty();
        }
        String lessonDir = mdPath.substring(0, mdPath.lastIndexOf('/') + 1);
        Map<String, String> code = new LinkedHashMap<>();
        for (String c : meta.codeOrEmpty()) {
            try {
                code.put(c, new String(readBytes(root, lessonDir + c, digest), StandardCharsets.UTF_8));
            } catch (NoSuchFileException e) {
                problems.add(mdPath + ": code file not found: " + c);
            }
        }
        return java.util.Optional.of(new LessonFile(ref, meta, text.substring(fm.end()), code));
    }

    private static <T> T read(Path root, String relative, Class<T> type, MessageDigest digest) {
        try {
            return YAML.readValue(readBytes(root, relative, digest), type);
        } catch (NoSuchFileException e) {
            throw new CurriculumException(List.of(relative + ": file not found"));
        } catch (JacksonException e) {
            throw new CurriculumException(List.of(relative + ": " + e.getOriginalMessage()));
        }
    }

    private static byte[] readBytes(Path root, String relative, MessageDigest digest) throws NoSuchFileException {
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
            return bytes;
        } catch (NoSuchFileException e) {
            throw e;
        } catch (IOException e) {
            throw new CurriculumException(List.of(relative + ": cannot read (" + e.getMessage() + ")"));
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
