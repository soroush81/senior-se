package com.ega.curriculum;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
class CurriculumQueries {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    CurriculumQueries(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    /** Active syllabus in four queries (phases, weeks, sessions, session topics). */
    Optional<CurriculumView> active(CurriculumDay today) {
        var version = jdbc.sql("SELECT id, version FROM curriculum.curriculum_versions WHERE active")
                .query((rs, n) -> Map.entry(rs.getLong(1), rs.getString(2))).optional();
        if (version.isEmpty()) {
            return Optional.empty();
        }
        long vid = version.get().getKey();

        Map<Long, List<String>> topicsBySession = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT st.session_plan_id, t.slug FROM curriculum.session_topics st
                JOIN curriculum.topics t ON t.id = st.topic_id
                JOIN curriculum.session_plans sp ON sp.id = st.session_plan_id
                WHERE sp.version_id = :vid ORDER BY st.session_plan_id, t.slug""")
                .param("vid", vid)
                .query(rs -> {
                    topicsBySession.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(rs.getString(2));
                });

        Map<Long, List<CurriculumView.Session>> sessionsByWeek = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT id, week_id, day_no, day_of_week, kind, title, est_minutes, difficulty, lesson_ref, content_status
                FROM curriculum.session_plans WHERE version_id = :vid ORDER BY day_no""")
                .param("vid", vid)
                .query(rs -> {
                    sessionsByWeek.computeIfAbsent(rs.getLong("week_id"), k -> new ArrayList<>()).add(
                            new CurriculumView.Session(rs.getInt("day_no"), rs.getInt("day_of_week"),
                                    rs.getString("kind"), rs.getString("title"), rs.getInt("est_minutes"),
                                    rs.getInt("difficulty"), rs.getString("lesson_ref"),
                                    rs.getString("content_status"),
                                    topicsBySession.getOrDefault(rs.getLong("id"), List.of())));
                });

        Map<Long, List<CurriculumView.Week>> weeksByPhase = new LinkedHashMap<>();
        jdbc.sql("SELECT id, phase_id, week_no, theme FROM curriculum.weeks WHERE version_id = :vid ORDER BY week_no")
                .param("vid", vid)
                .query(rs -> {
                    weeksByPhase.computeIfAbsent(rs.getLong("phase_id"), k -> new ArrayList<>()).add(
                            new CurriculumView.Week(rs.getInt("week_no"), rs.getString("theme"),
                                    sessionsByWeek.getOrDefault(rs.getLong("id"), List.of())));
                });

        List<CurriculumView.Phase> phases = jdbc.sql("""
                SELECT id, month_no, slug, title, title_fa, difficulty, objectives::text, targets::text, project
                FROM curriculum.phases WHERE version_id = :vid ORDER BY month_no""")
                .param("vid", vid)
                .query((rs, n) -> new CurriculumView.Phase(rs.getInt("month_no"), rs.getString("slug"),
                        rs.getString("title"), rs.getString("title_fa"), rs.getInt("difficulty"),
                        json.readValue(rs.getString("objectives"), new TypeReference<List<String>>() { }),
                        json.readValue(rs.getString("targets"), new TypeReference<Map<String, Double>>() { }),
                        rs.getString("project"), weeksByPhase.getOrDefault(rs.getLong("id"), List.of())))
                .list();
        return Optional.of(new CurriculumView(version.get().getValue(), today, phases));
    }
}
