package com.ega.identity;

import java.time.LocalDate;

public record Preferences(String timezone, String locale, String calendar, String theme,
                          LocalDate curriculumStartDate, int dailyMinutes) {
}
