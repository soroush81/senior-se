package com.ega.curriculum;

import java.util.List;
import java.util.Map;

/** YAML shapes of curriculum.yaml, syllabus/mNN.yaml and topics.yaml. Unknown keys are rejected. */
final class SyllabusModel {

    private SyllabusModel() {
    }

    record Manifest(String version, String title, int weeks, int daysPerWeek, List<String> months, String topics) {
    }

    record Month(int month, String slug, String title, String titleFa, int difficulty, List<String> objectives,
                 Map<String, Double> targets, String project, List<Week> weeks) {
    }

    record Week(int week, String theme, List<Session> sessions) {
    }

    record Session(int day, SessionKind kind, String title, List<String> topics, String lesson,
                   ContentStatus contentStatus, Integer estMinutes, Integer difficulty) {

        List<String> topicsOrEmpty() {
            return topics == null ? List.of() : topics;
        }

        ContentStatus statusOrDefault() {
            return contentStatus == null ? ContentStatus.SYLLABUS : contentStatus;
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

    enum ContentStatus { SYLLABUS, DRAFT, VALIDATED, REVIEWED }
}
