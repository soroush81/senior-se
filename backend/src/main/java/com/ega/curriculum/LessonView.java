package com.ega.curriculum;

import java.util.List;
import java.util.Map;

/** GET /api/v1/lessons/{dayNo}: the session for that day and, if written, its lesson. */
public record LessonView(int dayNo, int weekNo, int dayOfWeek, String kind, String sessionTitle,
                         List<String> topics, Lesson lesson, Integer previousDay, Integer nextDay) {

    public record Lesson(String ref, String title, String status, String statusNote, int difficulty, int minutes,
                         String bodyMd, List<Reference> references, Map<String, String> code) {
    }

    public record Reference(String title, String url) {
    }
}
