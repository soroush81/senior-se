package com.ega.curriculum;

import java.util.List;
import java.util.Map;

/** Read model for GET /api/v1/curriculum: the whole active syllabus plus where the learner is today. */
public record CurriculumView(String version, CurriculumDay today, List<Phase> phases) {

    public record Phase(int month, String slug, String title, String titleFa, int difficulty, List<String> objectives,
                        Map<String, Double> targets, String project, List<Week> weeks) {
    }

    public record Week(int week, String theme, List<Session> sessions) {
    }

    public record Session(int dayNo, int dayOfWeek, String kind, String title, int estMinutes, int difficulty,
                          String lessonRef, String contentStatus, List<String> topics) {
    }
}
