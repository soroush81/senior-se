package com.ega.curriculum;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CurriculumDayTest {

    static final ZoneId AMS = ZoneId.of("Europe/Amsterdam");
    static final LocalDate START = LocalDate.of(2026, 12, 5);

    static Clock at(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    @Test
    void firstDayStartsAtLocalMidnight() {
        // 23:30 UTC on Dec 4 is already 00:30 on Dec 5 in Amsterdam (UTC+1).
        var day = CurriculumDay.of(at("2026-12-04T23:30:00Z"), AMS, START);
        assertThat(day.status()).isEqualTo(CurriculumDay.Status.ACTIVE);
        assertThat(day.dayNo()).isEqualTo(1);
        assertThat(day.weekNo()).isEqualTo(1);
        assertThat(day.dayOfWeek()).isEqualTo(1);
    }

    @Test
    void beforeStartAndWithoutStartDate() {
        assertThat(CurriculumDay.of(at("2026-12-04T22:30:00Z"), AMS, START).status())
                .isEqualTo(CurriculumDay.Status.NOT_STARTED);
        assertThat(CurriculumDay.of(at("2026-12-04T22:30:00Z"), AMS, null).status())
                .isEqualTo(CurriculumDay.Status.NO_START_DATE);
    }

    @Test
    void weekBoundariesAndEnd() {
        var day8 = CurriculumDay.of(at("2026-12-12T12:00:00Z"), AMS, START);
        assertThat(day8.dayNo()).isEqualTo(8);
        assertThat(day8.weekNo()).isEqualTo(2);
        assertThat(day8.dayOfWeek()).isEqualTo(1);

        var last = CurriculumDay.of(at("2027-12-03T12:00:00Z"), AMS, START);
        assertThat(last.dayNo()).isEqualTo(364);
        assertThat(last.weekNo()).isEqualTo(52);
        assertThat(last.dayOfWeek()).isEqualTo(7);

        assertThat(CurriculumDay.of(at("2027-12-04T12:00:00Z"), AMS, START).status())
                .isEqualTo(CurriculumDay.Status.FINISHED);
    }

    @Test
    void daylightSavingChangeDoesNotSkipADay() {
        // Clocks go forward in Amsterdam on 2027-03-28. Day numbers stay calendar-based.
        var before = CurriculumDay.of(at("2027-03-27T22:30:00Z"), AMS, START); // 23:30 local, Mar 27
        var after = CurriculumDay.of(at("2027-03-28T22:30:00Z"), AMS, START);  // 00:30 local, Mar 29
        assertThat(after.dayNo() - before.dayNo()).isEqualTo(2);
        assertThat(before.localDate()).isEqualTo(LocalDate.of(2027, 3, 27));
        assertThat(after.localDate()).isEqualTo(LocalDate.of(2027, 3, 29));
    }
}
