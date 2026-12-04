-- M2: curriculum module. Syllabus rows are versioned (one copy per imported version); topics are global.
CREATE SCHEMA curriculum;

CREATE TABLE curriculum.competency_domains (
    code  text PRIMARY KEY,
    title text NOT NULL
);
INSERT INTO curriculum.competency_domains (code, title) VALUES
    ('JAVA', 'Java'), ('SPRING', 'Spring Boot'), ('CS', 'Computer Science'), ('DB', 'Databases'),
    ('ARCH', 'Architecture'), ('DIST', 'Distributed Systems'), ('SD', 'System Design'),
    ('INFRA', 'Infrastructure'), ('PERF', 'Performance & Reliability'), ('SEC', 'Security'),
    ('LEAD', 'Technical Leadership');

CREATE TABLE curriculum.topics (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug        text NOT NULL UNIQUE,
    domain_code text NOT NULL REFERENCES curriculum.competency_domains (code),
    title       text NOT NULL,
    level_hint  int  NOT NULL CHECK (level_hint BETWEEN 1 AND 5)
);

CREATE TABLE curriculum.topic_prerequisites (
    topic_id              bigint NOT NULL REFERENCES curriculum.topics (id) ON DELETE CASCADE,
    prerequisite_topic_id bigint NOT NULL REFERENCES curriculum.topics (id) ON DELETE CASCADE,
    PRIMARY KEY (topic_id, prerequisite_topic_id),
    CHECK (topic_id <> prerequisite_topic_id)
);

CREATE TABLE curriculum.curriculum_versions (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    version     text        NOT NULL UNIQUE,
    checksum    text        NOT NULL,
    imported_at timestamptz NOT NULL DEFAULT now(),
    active      boolean     NOT NULL DEFAULT false
);
CREATE UNIQUE INDEX curriculum_versions_one_active ON curriculum.curriculum_versions (active) WHERE active;

CREATE TABLE curriculum.phases (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    version_id bigint NOT NULL REFERENCES curriculum.curriculum_versions (id) ON DELETE CASCADE,
    month_no   int    NOT NULL CHECK (month_no BETWEEN 1 AND 12),
    slug       text   NOT NULL,
    title      text   NOT NULL,
    title_fa   text   NOT NULL,
    difficulty int    NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    objectives jsonb  NOT NULL,
    targets    jsonb  NOT NULL,
    project    text,
    UNIQUE (version_id, month_no)
);

CREATE TABLE curriculum.weeks (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    version_id bigint NOT NULL REFERENCES curriculum.curriculum_versions (id) ON DELETE CASCADE,
    phase_id   bigint NOT NULL REFERENCES curriculum.phases (id) ON DELETE CASCADE,
    week_no    int    NOT NULL CHECK (week_no BETWEEN 1 AND 52),
    theme      text   NOT NULL,
    UNIQUE (version_id, week_no)
);

CREATE TABLE curriculum.session_plans (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    version_id     bigint NOT NULL REFERENCES curriculum.curriculum_versions (id) ON DELETE CASCADE,
    week_id        bigint NOT NULL REFERENCES curriculum.weeks (id) ON DELETE CASCADE,
    day_no         int    NOT NULL CHECK (day_no BETWEEN 1 AND 364),
    day_of_week    int    NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    kind           text   NOT NULL CHECK (kind IN ('CORE', 'LAB', 'REVIEW', 'EXAM', 'PROJECT')),
    title          text   NOT NULL,
    est_minutes    int    NOT NULL DEFAULT 60,
    difficulty     int    NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    lesson_ref     text,
    content_status text   NOT NULL DEFAULT 'SYLLABUS' CHECK (content_status IN ('SYLLABUS', 'DRAFT', 'VALIDATED', 'REVIEWED')),
    UNIQUE (version_id, day_no)
);

CREATE TABLE curriculum.session_topics (
    session_plan_id bigint NOT NULL REFERENCES curriculum.session_plans (id) ON DELETE CASCADE,
    topic_id        bigint NOT NULL REFERENCES curriculum.topics (id),
    PRIMARY KEY (session_plan_id, topic_id)
);
CREATE INDEX session_topics_topic_idx ON curriculum.session_topics (topic_id);
