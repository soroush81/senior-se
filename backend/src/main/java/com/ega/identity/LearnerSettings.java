package com.ega.identity;

import java.time.LocalDate;
import java.time.ZoneId;

/** What other modules may know about a learner's schedule. */
public record LearnerSettings(ZoneId zone, LocalDate curriculumStartDate, int dailyMinutes) {
}
