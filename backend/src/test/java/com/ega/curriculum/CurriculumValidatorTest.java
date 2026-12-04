package com.ega.curriculum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs the validator against the real syllabus in the repository and against broken copies of it. */
class CurriculumValidatorTest {

    static final Path REPO_CURRICULUM = Path.of("../curriculum");

    @TempDir
    Path tmp;

    @Test
    void repositorySyllabusIsValid() {
        LoadedCurriculum c = CurriculumLoader.load(REPO_CURRICULUM);
        assertThat(CurriculumValidator.validate(c)).isEmpty();
        assertThat(c.lessons()).hasSizeGreaterThanOrEqualTo(2);
        assertThat(c.months()).hasSize(12);
        assertThat(c.months().stream().mapToInt(m -> m.weeks().size()).sum()).isEqualTo(52);
        assertThat(c.months().stream().flatMap(m -> m.weeks().stream()).mapToInt(w -> w.sessions().size()).sum())
                .isEqualTo(364);
    }

    @Test
    void checksumIsStableAndContentSensitive() throws IOException {
        Path copy = copyWith("syllabus/m05.yaml", null);
        assertThat(CurriculumLoader.load(copy).checksum()).isEqualTo(CurriculumLoader.load(REPO_CURRICULUM).checksum());
        Path changed = copyWith("syllabus/m05.yaml", s -> s.replace("Architecture decision records", "Architecture decision records!"));
        assertThat(CurriculumLoader.load(changed).checksum())
                .isNotEqualTo(CurriculumLoader.load(REPO_CURRICULUM).checksum());
    }

    @Test
    void unknownTopicIsReported() throws IOException {
        assertThat(problems("syllabus/m02.yaml", s -> s.replace("topics: [db.acid]", "topics: [db.nope]")))
                .anyMatch(p -> p.contains("unknown topic db.nope"));
    }

    @Test
    void prerequisiteCycleIsReported() throws IOException {
        assertThat(problems("topics.yaml", s -> s.replace(
                "{slug: db.acid, domain: DB, title: \"ACID\", level: 2}",
                "{slug: db.acid, domain: DB, title: \"ACID\", level: 2, requires: [db.isolation-levels]}")))
                .anyMatch(p -> p.contains("prerequisite cycle"));
    }

    @Test
    void wrongKindOnDaySixIsReported() throws IOException {
        assertThat(problems("syllabus/m02.yaml", s -> s.replace(
                "{day: 6, kind: LAB, title: \"Lab: schema and indexes for a product catalog\"",
                "{day: 6, kind: REVIEW, title: \"Lab: schema and indexes for a product catalog\"")))
                .anyMatch(p -> p.contains("week 5 day 6: kind REVIEW not allowed"));
    }

    @Test
    void missingSessionAndBrokenWeekOrderAreReported() throws IOException {
        List<String> p = problems("syllabus/m04.yaml", s -> s.replace("week: 15", "week: 16"));
        assertThat(p).anyMatch(x -> x.contains("week 16: expected week 15"));
    }

    @Test
    void missingLessonFileIsReported() throws IOException {
        assertThat(problems("syllabus/m01.yaml", s -> s.replace("lesson: m01/w01/d02-requirements",
                "lesson: m01/w01/d02-does-not-exist")))
                .anyMatch(p -> p.contains("lesson file not found: m01/w01/d02-does-not-exist.md"));
    }

    static final String D02 = "lessons/m01/w01/d02-requirements.md";

    @Test
    void urlThatIsNotADeclaredReferenceIsReported() throws IOException {
        assertThat(problems(D02, s -> s.replace("## ۱۳. نکات کلیدی", "See https://docs.oracle.com/extra\n\n## ۱۳. نکات کلیدی")))
                .anyMatch(p -> p.contains("not a declared reference: https://docs.oracle.com/extra"));
    }

    @Test
    void referenceOnAHostOutsideTheAllowlistIsReported() throws IOException {
        assertThat(problems(D02, s -> s.replace("https://sre.google/sre-book/embracing-risk/",
                "https://example.com/embracing-risk/")))
                .anyMatch(p -> p.contains("reference host not in sources.yaml: example.com"));
    }

    @Test
    void missingLessonPartIsReported() throws IOException {
        assertThat(problems(D02, s -> s.replace("## ۸. Trade-offها", "## Trade-offها")))
                .anyMatch(p -> p.contains("need sections ## ۱. .. ## ۱۳."));
    }

    @Test
    void unlistedCodeLinkIsReported() throws IOException {
        assertThat(problems(D02, s -> s.replace("## ۹. تمرین", "See [the diagram](code/Design.java).\n\n## ۹. تمرین")))
                .anyMatch(p -> p.contains("linked code file is not listed in front matter: code/Design.java"));
    }

    @Test
    void lessonTopicsMustMatchTheSession() throws IOException {
        assertThat(problems(D02, s -> s.replace("topics: [sd.requirements]", "topics: [sd.process]")))
                .anyMatch(p -> p.contains("differ from the session's"));
    }

    @Test
    void lessonWithoutFrontMatterIsReported() throws IOException {
        assertThat(problems(D02, s -> s.substring(s.indexOf("\n---\n") + 5)))
                .anyMatch(p -> p.contains("missing YAML front matter"));
    }

    @Test
    void lessonEditChangesTheChecksum() throws IOException {
        Path changed = copyWith(D02, s -> s.replace("سؤال‌های روشن‌کننده", "سؤال‌های روشن کننده"));
        assertThat(CurriculumLoader.load(changed).checksum())
                .isNotEqualTo(CurriculumLoader.load(REPO_CURRICULUM).checksum());
    }

    @Test
    void unknownYamlKeysAreRejected() throws IOException {
        Path copy = copyWith("syllabus/m06.yaml", s -> s.replace("difficulty: 4", "difficulty: 4\nunexpected: 1"));
        assertThatThrownBy(() -> CurriculumLoader.load(copy)).isInstanceOf(CurriculumException.class)
                .hasMessageContaining("syllabus/m06.yaml");
    }

    private List<String> problems(String file, UnaryOperator<String> edit) throws IOException {
        Path copy = copyWith(file, edit);
        return CurriculumValidator.validate(CurriculumLoader.load(copy));
    }

    /** Copies curriculum.yaml, topics.yaml, syllabus/ and lessons/*.md, editing one file (edit may be null). */
    private Path copyWith(String file, UnaryOperator<String> edit) throws IOException {
        Path target = Files.createTempDirectory(tmp, "c");
        try (var paths = Files.walk(REPO_CURRICULUM)) {
            for (Path src : paths.filter(Files::isRegularFile).toList()) {
                String rel = REPO_CURRICULUM.relativize(src).toString().replace('\\', '/');
                if (!(rel.endsWith(".yaml") || (rel.startsWith("lessons/") && (rel.endsWith(".md") || rel.endsWith(".java"))))) {
                    continue;
                }
                Path dst = target.resolve(rel);
                Files.createDirectories(dst.getParent());
                String content = Files.readString(src);
                if (rel.equals(file) && edit != null) {
                    String edited = edit.apply(content);
                    assertThat(edited).as("edit must change " + file).isNotEqualTo(content);
                    content = edited;
                }
                Files.writeString(dst, content);
            }
        }
        return target;
    }
}
