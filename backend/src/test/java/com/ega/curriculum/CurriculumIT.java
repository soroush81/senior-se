package com.ega.curriculum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ega.TestBrowser;
import com.ega.TestcontainersConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** AC-3.1 / AC-3.2: the real syllabus is imported at startup, idempotently and versioned, and served by the API. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "ega.identity.admin-email=admin@example.test",
        "ega.identity.admin-initial-password=initial-pass-123",
        "ega.curriculum.dir=../curriculum"
})
@Import(TestcontainersConfig.class)
class CurriculumIT {

    static final Path REPO = Path.of("../curriculum");

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    CurriculumImporter importer;

    @Autowired
    JsonMapper json;

    @TempDir
    Path tmp;

    @AfterEach
    void restoreRepositoryVersion() {
        importer.importFrom(REPO); // re-activates the repository version if a test switched it
    }

    @Test
    void startupImportLoadsTheWholeYear() {
        assertThat(count("SELECT count(*) FROM curriculum.curriculum_versions WHERE active")).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM curriculum.phases p JOIN curriculum.curriculum_versions v "
                + "ON v.id = p.version_id WHERE v.active")).isEqualTo(12);
        assertThat(count("SELECT count(*) FROM curriculum.weeks w JOIN curriculum.curriculum_versions v "
                + "ON v.id = w.version_id WHERE v.active")).isEqualTo(52);
        assertThat(count("SELECT count(*) FROM curriculum.session_plans s JOIN curriculum.curriculum_versions v "
                + "ON v.id = s.version_id WHERE v.active")).isEqualTo(364);
        assertThat(count("SELECT count(*) FROM curriculum.session_plans s JOIN curriculum.curriculum_versions v "
                + "ON v.id = s.version_id WHERE v.active AND s.content_status = 'VALIDATED'")).isGreaterThanOrEqualTo(7);
        assertThat(count("SELECT count(*) FROM curriculum.topics")).isGreaterThan(150);
        assertThat(count("SELECT count(*) FROM curriculum.lessons l JOIN curriculum.curriculum_versions v "
                + "ON v.id = l.version_id WHERE v.active")).isGreaterThanOrEqualTo(7);
    }

    @Test
    void secondImportChangesNothing() {
        Map<String, Long> before = snapshot();
        var result = importer.importFrom(REPO);
        assertThat(result.outcome()).isEqualTo(CurriculumImporter.Outcome.UNCHANGED);
        assertThat(snapshot()).isEqualTo(before);
    }

    @Test
    void changedContentUnderTheSameVersionIsRefused() throws IOException {
        Path copy = copyWith(s -> s.replace("\"Kafka architecture\"", "\"Kafka architecture (edited)\""), false);
        assertThatThrownBy(() -> importer.importFrom(copy)).isInstanceOf(CurriculumException.class)
                .hasMessageContaining("bump 'version'");
    }

    @Test
    void newVersionIsImportedAndActivatedThenOldOneCanComeBack() throws IOException {
        String repoVersion = activeVersion();
        Path copy = copyWith(s -> s.replace("\"Kafka architecture\"", "\"Kafka architecture (v2)\""), true);
        var imported = importer.importFrom(copy);
        assertThat(imported.outcome()).isEqualTo(CurriculumImporter.Outcome.IMPORTED);
        assertThat(activeVersion()).isEqualTo(imported.version()).isNotEqualTo(repoVersion);
        assertThat(count("SELECT count(*) FROM curriculum.curriculum_versions")).isGreaterThanOrEqualTo(2);

        var back = importer.importFrom(REPO);
        assertThat(back.outcome()).isEqualTo(CurriculumImporter.Outcome.ACTIVATED);
        assertThat(activeVersion()).isEqualTo(repoVersion);
    }

    @Test
    void apiServesTheSyllabusWithTodaysPosition() throws Exception {
        TestBrowser b = loggedInAdmin();
        assertThat(b.patchWithCsrf("/api/v1/me", "{\"curriculumStartDate\":\"2026-12-05\"}").statusCode())
                .isEqualTo(200);
        var response = b.get("/api/v1/curriculum");
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode body = json.readTree(response.body());
        assertThat(body.get("phases")).hasSize(12);
        JsonNode week1 = body.get("phases").get(0).get("weeks").get(0);
        assertThat(week1.get("sessions")).hasSize(7);
        assertThat(week1.get("sessions").get(0).get("lessonRef").asString()).isEqualTo("m01/w01/d01-jvm-architecture");
        assertThat(week1.get("sessions").get(0).get("topics").get(0).asString()).isEqualTo("java.jvm-architecture");
        assertThat(body.get("today").get("status").asString()).isIn("ACTIVE", "NOT_STARTED", "FINISHED");
    }

    @Test
    void lessonApiServesContentReferencesAndCode() throws Exception {
        TestBrowser b = loggedInAdmin();
        JsonNode day2 = json.readTree(b.get("/api/v1/lessons/2").body());
        assertThat(day2.get("kind").asString()).isEqualTo("CORE");
        JsonNode lesson = day2.get("lesson");
        assertThat(lesson.get("status").asString()).isEqualTo("VALIDATED");
        assertThat(lesson.get("statusNote").asString()).isNotBlank();
        assertThat(lesson.get("bodyMd").asString()).contains("## ۱۳.");
        assertThat(lesson.get("references").get(0).get("url").asString()).startsWith("https://");
        assertThat(lesson.get("code").get("code/Escape.java").asString()).contains("class Escape");
        assertThat(day2.get("previousDay").asInt()).isEqualTo(1);

        JsonNode later = json.readTree(b.get("/api/v1/lessons/300").body());
        assertThat(later.get("lesson").isNull()).isTrue();
        assertThat(later.get("sessionTitle").asString()).isNotBlank();
        assertThat(b.get("/api/v1/lessons/365").statusCode()).isEqualTo(404);
        assertThat(new TestBrowser(port).from("198.51.100.32").get("/api/v1/lessons/1").statusCode()).isEqualTo(401);
    }

    @Test
    void importEndpointIsAdminOnlyAndIdempotent() {
        assertThat(new TestBrowser(port).from("198.51.100.30").postWithCsrf("/api/v1/admin/curriculum/import", "")
                .statusCode()).isEqualTo(401);
        TestBrowser admin = loggedInAdmin();
        var response = admin.postWithCsrf("/api/v1/admin/curriculum/import", "");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"outcome\":\"UNCHANGED\"");
        assertThat(count("SELECT count(*) FROM identity.audit_log WHERE action = 'CURRICULUM_IMPORT'")).isPositive();
    }

    /** Logs in as the bootstrap admin; the first-login password change is covered by IdentityIT. */
    private TestBrowser loggedInAdmin() {
        jdbc.sql("UPDATE identity.users SET must_change_password = false WHERE email = 'admin@example.test'")
                .update();
        TestBrowser b = new TestBrowser(port).from("198.51.100.31");
        assertThat(b.login("admin@example.test", "initial-pass-123").statusCode()).isEqualTo(204);
        return b;
    }

    private String activeVersion() {
        return jdbc.sql("SELECT version FROM curriculum.curriculum_versions WHERE active").query(String.class).single();
    }

    private long count(String sql) {
        return jdbc.sql(sql).query(Long.class).single();
    }

    private Map<String, Long> snapshot() {
        return Map.of(
                "versions", count("SELECT count(*) FROM curriculum.curriculum_versions"),
                "phases", count("SELECT count(*) FROM curriculum.phases"),
                "weeks", count("SELECT count(*) FROM curriculum.weeks"),
                "sessions", count("SELECT count(*) FROM curriculum.session_plans"),
                "sessionTopics", count("SELECT count(*) FROM curriculum.session_topics"),
                "topics", count("SELECT count(*) FROM curriculum.topics"),
                "prereqs", count("SELECT count(*) FROM curriculum.topic_prerequisites"),
                "lessons", count("SELECT count(*) FROM curriculum.lessons"));
    }

    /** Copy of the repository curriculum with m07.yaml edited; optionally with a bumped version. */
    private Path copyWith(java.util.function.UnaryOperator<String> editM07, boolean bumpVersion) throws IOException {
        Path target = Files.createTempDirectory(tmp, "c");
        try (var paths = Files.walk(REPO)) {
            for (Path src : paths.filter(Files::isRegularFile).toList()) {
                String rel = REPO.relativize(src).toString().replace('\\', '/');
                if (!(rel.endsWith(".yaml") || (rel.startsWith("lessons/") && (rel.endsWith(".md") || rel.endsWith(".java"))))) {
                    continue;
                }
                Path dst = target.resolve(rel);
                Files.createDirectories(dst.getParent());
                String content = Files.readString(src);
                if (rel.equals("syllabus/m07.yaml")) {
                    String edited = editM07.apply(content);
                    assertThat(edited).as("the edit must change m07.yaml").isNotEqualTo(content);
                    content = edited;
                }
                if (rel.equals("curriculum.yaml") && bumpVersion) {
                    content = content.replaceFirst("version: (\\S+)", "version: 2099.1.1");
                }
                Files.writeString(dst, content);
            }
        }
        return target;
    }
}
