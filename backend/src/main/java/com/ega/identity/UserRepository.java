package com.ega.identity;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class UserRepository {

    private static final String COLUMNS =
            "id, public_id, email, password_hash, display_name, role, status, must_change_password";

    private final JdbcClient jdbc;

    UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long count() {
        return jdbc.sql("SELECT count(*) FROM identity.users").query(Long.class).single();
    }

    Optional<UserAccount> findByEmail(String email) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM identity.users WHERE email = :email")
                .param("email", email).query(UserRepository::map).optional();
    }

    Optional<UserAccount> findById(long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM identity.users WHERE id = :id")
                .param("id", id).query(UserRepository::map).optional();
    }

    long insert(String email, String passwordHash, String displayName, Role role, boolean mustChangePassword) {
        return jdbc.sql("""
                INSERT INTO identity.users (public_id, email, password_hash, display_name, role, must_change_password)
                VALUES (:publicId, :email, :hash, :name, :role, :mustChange) RETURNING id""")
                .param("publicId", UUID.randomUUID()).param("email", email).param("hash", passwordHash)
                .param("name", displayName).param("role", role.name()).param("mustChange", mustChangePassword)
                .query(Long.class).single();
    }

    void updatePassword(long id, String passwordHash) {
        jdbc.sql("""
                UPDATE identity.users SET password_hash = :hash, must_change_password = false,
                       password_changed_at = now() WHERE id = :id""")
                .param("hash", passwordHash).param("id", id).update();
    }

    void updateDisplayName(long id, String displayName) {
        jdbc.sql("UPDATE identity.users SET display_name = :name WHERE id = :id")
                .param("name", displayName).param("id", id).update();
    }

    void insertDefaultPreferences(long userId, String timezone) {
        jdbc.sql("INSERT INTO identity.user_preferences (user_id, timezone) VALUES (:id, :tz)")
                .param("id", userId).param("tz", timezone).update();
    }

    Preferences preferences(long userId) {
        return jdbc.sql("""
                SELECT timezone, locale, calendar, theme, curriculum_start_date, daily_minutes
                FROM identity.user_preferences WHERE user_id = :id""")
                .param("id", userId)
                .query((rs, n) -> new Preferences(rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getObject(5, java.time.LocalDate.class), rs.getInt(6)))
                .single();
    }

    void updatePreferences(long userId, Preferences p) {
        jdbc.sql("""
                UPDATE identity.user_preferences SET timezone = :tz, locale = :locale, calendar = :calendar,
                       theme = :theme, curriculum_start_date = :start, daily_minutes = :minutes
                WHERE user_id = :id""")
                .param("tz", p.timezone()).param("locale", p.locale()).param("calendar", p.calendar())
                .param("theme", p.theme()).param("start", p.curriculumStartDate())
                .param("minutes", p.dailyMinutes()).param("id", userId).update();
    }

    private static UserAccount map(ResultSet rs, int rowNum) throws SQLException {
        return new UserAccount(rs.getLong("id"), rs.getObject("public_id", UUID.class), rs.getString("email"),
                rs.getString("password_hash"), rs.getString("display_name"), Role.valueOf(rs.getString("role")),
                "ACTIVE".equals(rs.getString("status")), rs.getBoolean("must_change_password"));
    }
}
