-- M1: identity module (users, preferences, audit) + Spring Session JDBC tables.
CREATE SCHEMA identity;

CREATE TABLE identity.users (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            uuid        NOT NULL UNIQUE,
    email                citext      NOT NULL UNIQUE,
    password_hash        text        NOT NULL,
    display_name         text        NOT NULL,
    role                 text        NOT NULL CHECK (role IN ('ADMIN', 'LEARNER')),
    status               text        NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED')),
    must_change_password boolean     NOT NULL DEFAULT false,
    password_changed_at  timestamptz,
    created_at           timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE identity.user_preferences (
    user_id                bigint PRIMARY KEY REFERENCES identity.users (id) ON DELETE CASCADE,
    timezone               text   NOT NULL,
    locale                 text   NOT NULL DEFAULT 'fa',
    calendar               text   NOT NULL DEFAULT 'jalali' CHECK (calendar IN ('jalali', 'gregorian')),
    theme                  text   NOT NULL DEFAULT 'auto' CHECK (theme IN ('auto', 'light', 'dark')),
    curriculum_start_date  date,
    daily_minutes          int    NOT NULL DEFAULT 60 CHECK (daily_minutes BETWEEN 15 AND 240)
);

-- Append-only. Never stores secrets, tokens, passwords or message content.
CREATE TABLE identity.audit_log (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         bigint REFERENCES identity.users (id) ON DELETE SET NULL,
    action          text        NOT NULL,
    target_type     text,
    target_id       text,
    ip_hash         text,
    user_agent_hash text,
    details         jsonb,
    created_at      timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_log_created_at_idx ON identity.audit_log (created_at);
CREATE INDEX audit_log_user_idx ON identity.audit_log (user_id, created_at DESC);

-- Random per-installation key for keyed hashing (HMAC) of IPs/user agents in the audit log.
CREATE TABLE identity.installation_keys (
    name       text PRIMARY KEY,
    key_bytes  bytea       NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

-- Spring Session JDBC (copied from spring-session-jdbc schema-postgresql.sql).
CREATE TABLE spring_session (
    primary_id            char(36) NOT NULL,
    session_id            char(36) NOT NULL,
    creation_time         bigint   NOT NULL,
    last_access_time      bigint   NOT NULL,
    max_inactive_interval int      NOT NULL,
    expiry_time           bigint   NOT NULL,
    principal_name        varchar(100),
    CONSTRAINT spring_session_pk PRIMARY KEY (primary_id)
);
CREATE UNIQUE INDEX spring_session_ix1 ON spring_session (session_id);
CREATE INDEX spring_session_ix2 ON spring_session (expiry_time);
CREATE INDEX spring_session_ix3 ON spring_session (principal_name);

CREATE TABLE spring_session_attributes (
    session_primary_id char(36)     NOT NULL,
    attribute_name     varchar(200) NOT NULL,
    attribute_bytes    bytea        NOT NULL,
    CONSTRAINT spring_session_attributes_pk PRIMARY KEY (session_primary_id, attribute_name),
    CONSTRAINT spring_session_attributes_fk FOREIGN KEY (session_primary_id)
        REFERENCES spring_session (primary_id) ON DELETE CASCADE
);
