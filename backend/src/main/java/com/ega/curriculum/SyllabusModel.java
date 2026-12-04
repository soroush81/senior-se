package com.ega.curriculum;

import java.util.List;
import java.util.Map;

/** YAML shapes of curriculum.yaml, syllabus/mNN.yaml and topics.yaml. Unknown keys are rejected. */
final class SyllabusModel {

    private SyllabusModel() {
    }

    record Manifest(String version, String title, int weeks, int daysPerWeek, List<String> months, String topics,
                    String sources) {
    }

    record SourcesFile(List<String> hosts) {
    }

    record Month(int month, String slug, String title, String titleFa, int difficulty, List<String> objectives,
                 Map<String, Double> targets, String project, List<Week> weeks) {
    }

    record Week(int week, String theme, List<Session> sessions) {
    }

    /** {@code lesson}: path under lessons/ without ".md"; the lesson file carries its own status. */
    record Session(int day, SessionKind kind, String title, List<String> topics, String lesson,
                   Integer estMinutes, Integer difficulty) {

        List<String> topicsOrEmpty() {
            return topics == null ? List.of() : topics;
        }
    }

    record TopicsFile(List<Topic> topics) {
    }

    record Topic(String slug, String domain, String title, int level, List<String> requires) {

        List<String> requiresOrEmpty() {
            return requires == null ? List.of() : requires;
        }
    }

    enum SessionKind { CORE, LAB, REVIEW, EXAM, PROJECT }

    /** SYLLABUS = no lesson file yet. A lesson file is DRAFT, VALIDATED or REVIEWED. */
    enum ContentStatus { SYLLABUS, DRAFT, VALIDATED, REVIEWED }

    /** YAML front matter of a lesson file (between the leading "---" lines). */
    record LessonMeta(String id, String title, SessionKind kind, ContentStatus status, String statusNote,
                      int difficulty, int minutes, List<String> topics, List<String> code,
                      List<Reference> references) {

        List<String> topicsOrEmpty() {
            return topics == null ? List.of() : topics;
        }

        List<String> codeOrEmpty() {
            return code == null ? List.of() : code;
        }

        List<Reference> referencesOrEmpty() {
            return references == null ? List.of() : references;
        }
    }

    record Reference(String title, String url) {
    }
}
