package com.ega.identity;

import java.time.ZoneId;
import org.springframework.stereotype.Service;

/** Public API of the identity module for schedule-related preferences. */
@Service
public class LearnerSettingsService {

    private final UserRepository users;

    LearnerSettingsService(UserRepository users) {
        this.users = users;
    }

    public LearnerSettings forUser(long userId) {
        Preferences p = users.preferences(userId);
        return new LearnerSettings(ZoneId.of(p.timezone()), p.curriculumStartDate(), p.dailyMinutes());
    }
}
