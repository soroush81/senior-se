package com.ega.curriculum;

import com.ega.curriculum.SyllabusModel.Month;
import com.ega.curriculum.SyllabusModel.Session;
import com.ega.curriculum.SyllabusModel.Topic;
import com.ega.curriculum.SyllabusModel.Week;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Imports the syllabus into the database (AC-3.2):
 * <ul>
 *   <li>same version + same checksum, already active → UNCHANGED (nothing is written);</li>
 *   <li>same version + same checksum, not active → ACTIVATED (switch back to it);</li>
 *   <li>same version + different checksum → refused: content changed without a version bump;</li>
 *   <li>new version → IMPORTED as a full new copy, and made the active version.</li>
 * </ul>
 * Topics are global (evidence will point at them): upserted by slug, never deleted.
 */
@Service
public class CurriculumImporter {

    public enum Outcome { IMPORTED, ACTIVATED, UNCHANGED }

    public record Result(String version, String checksum, Outcome outcome) {
    }

    private static final Logger log = LoggerFactory.getLogger(CurriculumImporter.class);

    private final JdbcClient jdbc;
    private final JsonMapper json;

    CurriculumImporter(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional
    public Result importFrom(Path dir) {
        LoadedCurriculum c = CurriculumLoader.load(dir);
        List<String> problems = CurriculumValidator.validate(c);
        if (!problems.isEmpty()) {
            throw new CurriculumException(problems);
        }
        String version = c.manifest().version();
        // Serialize concurrent imports (startup runner vs admin call) for this transaction.
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtext('curriculum-import'))").query().singleRow();

        var row = jdbc.sql("SELECT id, checksum, active FROM curriculum.curriculum_versions WHERE version = :v")
                .param("v", version)
                .query((rs, n) -> new VersionRow(rs.getLong(1), rs.getString(2), rs.getBoolean(3)))
                .optional();
        if (row.isPresent()) {
            VersionRow v = row.get();
            if (!v.checksum().equals(c.checksum())) {
                throw new CurriculumException(List.of("version " + version
                        + " was already imported with different content; bump 'version' in curriculum.yaml"));
            }
            if (v.active()) {
                return new Result(version, c.checksum(), Outcome.UNCHANGED);
            }
            activate(v.id());
            log.info("Curriculum version {} re-activated", version);
            return new Result(version, c.checksum(), Outcome.ACTIVATED);
        }

        Map<String, Long> topicIds = upsertTopics(c.topics());
        long versionId = jdbc.sql("""
                INSERT INTO curriculum.curriculum_versions (version, checksum) VALUES (:v, :c) RETURNING id""")
                .param("v", version).param("c", c.checksum()).query(Long.class).single();
        int sessions = 0;
        int lessons = 0;
        for (Month m : c.months()) {
            long phaseId = jdbc.sql("""
                    INSERT INTO curriculum.phases (version_id, month_no, slug, title, title_fa, difficulty,
                                                   objectives, targets, project)
                    VALUES (:vid, :no, :slug, :title, :titleFa, :difficulty,
                            CAST(:objectives AS jsonb), CAST(:targets AS jsonb), :project)
                    RETURNING id""")
                    .param("vid", versionId).param("no", m.month()).param("slug", m.slug())
                    .param("title", m.title()).param("titleFa", m.titleFa()).param("difficulty", m.difficulty())
                    .param("objectives", json.writeValueAsString(m.objectives() == null ? List.of() : m.objectives()))
                    .param("targets", json.writeValueAsString(m.targets() == null ? Map.of() : m.targets()))
                    .param("project", m.project())
                    .query(Long.class).single();
            for (Week w : m.weeks()) {
                long weekId = jdbc.sql("""
                        INSERT INTO curriculum.weeks (version_id, phase_id, week_no, theme)
                        VALUES (:vid, :pid, :no, :theme) RETURNING id""")
                        .param("vid", versionId).param("pid", phaseId).param("no", w.week())
                        .param("theme", w.theme()).query(Long.class).single();
                for (Session s : w.sessions()) {
                    int dayNo = (w.week() - 1) * 7 + s.day();
                    long sessionId = jdbc.sql("""
                            INSERT INTO curriculum.session_plans (version_id, week_id, day_no, day_of_week, kind,
                                   title, est_minutes, difficulty, lesson_ref, content_status)
                            VALUES (:vid, :wid, :dayNo, :dow, :kind, :title, :minutes, :difficulty, :lesson, :status)
                            RETURNING id""")
                            .param("vid", versionId).param("wid", weekId).param("dayNo", dayNo)
                            .param("dow", s.day()).param("kind", s.kind().name()).param("title", s.title())
                            .param("minutes", s.estMinutes() != null ? s.estMinutes() : 60)
                            .param("difficulty", s.difficulty() != null ? s.difficulty() : m.difficulty())
                            .param("lesson", s.lesson()).param("status", contentStatus(c, s))
                            .query(Long.class).single();
                    if (s.lesson() != null) {
                        insertLesson(versionId, sessionId, c.lessons().get(s.lesson()));
                        lessons++;
                    }
                    for (String t : s.topicsOrEmpty()) {
                        jdbc.sql("INSERT INTO curriculum.session_topics (session_plan_id, topic_id) VALUES (:s, :t)")
                                .param("s", sessionId).param("t", topicIds.get(t)).update();
                    }
                    sessions++;
                }
            }
        }
        activate(versionId);
        log.info("Curriculum version {} imported: {} sessions, {} lessons, {} topics", version, sessions, lessons,
                topicIds.size());
        return new Result(version, c.checksum(), Outcome.IMPORTED);
    }

    private static String contentStatus(LoadedCurriculum c, Session s) {
        return s.lesson() == null ? SyllabusModel.ContentStatus.SYLLABUS.name()
                : c.lessons().get(s.lesson()).meta().status().name();
    }

    private void insertLesson(long versionId, long sessionId, LessonFile l) {
        var m = l.meta();
        jdbc.sql("""
                INSERT INTO curriculum.lessons (version_id, session_plan_id, ref, title, status, status_note,
                                                difficulty, minutes, body_md, refs, code)
                VALUES (:vid, :sid, :ref, :title, :status, :note, :difficulty, :minutes, :body,
                        CAST(:refs AS jsonb), CAST(:code AS jsonb))""")
                .param("vid", versionId).param("sid", sessionId).param("ref", l.ref()).param("title", m.title())
                .param("status", m.status().name()).param("note", m.statusNote()).param("difficulty", m.difficulty())
                .param("minutes", m.minutes()).param("body", l.body())
                .param("refs", json.writeValueAsString(m.referencesOrEmpty()))
                .param("code", json.writeValueAsString(l.code()))
                .update();
    }

    private Map<String, Long> upsertTopics(List<Topic> topics) {
        Map<String, Long> ids = new HashMap<>();
        for (Topic t : topics) {
            long id = jdbc.sql("""
                    INSERT INTO curriculum.topics (slug, domain_code, title, level_hint)
                    VALUES (:slug, :domain, :title, :level)
                    ON CONFLICT (slug) DO UPDATE SET domain_code = EXCLUDED.domain_code,
                        title = EXCLUDED.title, level_hint = EXCLUDED.level_hint
                    RETURNING id""")
                    .param("slug", t.slug()).param("domain", t.domain()).param("title", t.title())
                    .param("level", t.level()).query(Long.class).single();
            ids.put(t.slug(), id);
        }
        for (Topic t : topics) {
            long id = ids.get(t.slug());
            jdbc.sql("DELETE FROM curriculum.topic_prerequisites WHERE topic_id = :id").param("id", id).update();
            for (String r : t.requiresOrEmpty()) {
                jdbc.sql("INSERT INTO curriculum.topic_prerequisites (topic_id, prerequisite_topic_id) VALUES (:a, :b)")
                        .param("a", id).param("b", ids.get(r)).update();
            }
        }
        return ids;
    }

    private void activate(long versionId) {
        jdbc.sql("UPDATE curriculum.curriculum_versions SET active = false WHERE active AND id <> :id")
                .param("id", versionId).update();
        jdbc.sql("UPDATE curriculum.curriculum_versions SET active = true WHERE id = :id")
                .param("id", versionId).update();
    }

    private record VersionRow(long id, String checksum, boolean active) {
    }
}
