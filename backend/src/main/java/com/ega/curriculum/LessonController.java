package com.ega.curriculum;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Lessons of the active curriculum version. Content is the same for every user (no ownership check needed). */
@RestController
@RequestMapping("/api/v1/lessons")
class LessonController {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    LessonController(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @GetMapping("/{dayNo}")
    ResponseEntity<?> lesson(@PathVariable int dayNo) {
        if (dayNo < 1 || dayNo > CurriculumDay.DAYS) {
            return notFound("No such day: " + dayNo);
        }
        var row = jdbc.sql("""
                SELECT sp.id, sp.day_no, w.week_no, sp.day_of_week, sp.kind, sp.title,
                       l.ref, l.title AS l_title, l.status, l.status_note, l.difficulty, l.minutes, l.body_md,
                       l.refs::text AS refs, l.code::text AS code
                FROM curriculum.session_plans sp
                JOIN curriculum.weeks w ON w.id = sp.week_id
                JOIN curriculum.curriculum_versions v ON v.id = sp.version_id AND v.active
                LEFT JOIN curriculum.lessons l ON l.session_plan_id = sp.id
                WHERE sp.day_no = :day""")
                .param("day", dayNo)
                .query((rs, n) -> {
                    long sessionId = rs.getLong("id");
                    LessonView.Lesson lesson = rs.getString("ref") == null ? null : new LessonView.Lesson(
                            rs.getString("ref"), rs.getString("l_title"), rs.getString("status"),
                            rs.getString("status_note"), rs.getInt("difficulty"), rs.getInt("minutes"),
                            rs.getString("body_md"),
                            json.readValue(rs.getString("refs"), new TypeReference<List<LessonView.Reference>>() { }),
                            json.readValue(rs.getString("code"), new TypeReference<Map<String, String>>() { }));
                    return new LessonView(rs.getInt("day_no"), rs.getInt("week_no"), rs.getInt("day_of_week"),
                            rs.getString("kind"), rs.getString("title"), topics(sessionId), lesson,
                            dayNo > 1 ? dayNo - 1 : null, dayNo < CurriculumDay.DAYS ? dayNo + 1 : null);
                })
                .optional();
        return row.<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> notFound("No curriculum has been imported yet."));
    }

    private List<String> topics(long sessionId) {
        return jdbc.sql("""
                SELECT t.slug FROM curriculum.session_topics st JOIN curriculum.topics t ON t.id = st.topic_id
                WHERE st.session_plan_id = :id ORDER BY t.slug""")
                .param("id", sessionId).query(String.class).list();
    }

    private static ResponseEntity<ProblemDetail> notFound(String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, detail);
        problem.setType(URI.create("urn:ega:lesson-not-found"));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }
}
