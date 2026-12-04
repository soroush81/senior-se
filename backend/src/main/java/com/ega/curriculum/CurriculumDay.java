package com.ega.curriculum;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Calendar position in the 364-day program: day 1 is the start date in the learner's time zone.
 * This is the plain calendar day; skipped or shifted sessions are handled by the daily engine (M4).
 */
public record CurriculumDay(Status status, LocalDate localDate, Integer dayNo, Integer weekNo, Integer dayOfWeek) {

    public static final int DAYS = 364;

    public enum Status { NO_START_DATE, NOT_STARTED, ACTIVE, FINISHED }

    public static CurriculumDay of(Clock clock, ZoneId zone, LocalDate startDate) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        if (startDate == null) {
            return new CurriculumDay(Status.NO_START_DATE, today, null, null, null);
        }
        long day = ChronoUnit.DAYS.between(startDate, today) + 1;
        if (day < 1) {
            return new CurriculumDay(Status.NOT_STARTED, today, null, null, null);
        }
        if (day > DAYS) {
            return new CurriculumDay(Status.FINISHED, today, null, null, null);
        }
        int d = (int) day;
        return new CurriculumDay(Status.ACTIVE, today, d, (d - 1) / 7 + 1, (d - 1) % 7 + 1);
    }
}
