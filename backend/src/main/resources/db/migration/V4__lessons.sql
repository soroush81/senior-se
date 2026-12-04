-- M3: lesson content (Markdown + front matter, see docs/curriculum/LESSON_FORMAT.md), one copy per curriculum version.
CREATE TABLE curriculum.lessons (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    version_id      bigint NOT NULL REFERENCES curriculum.curriculum_versions (id) ON DELETE CASCADE,
    session_plan_id bigint NOT NULL UNIQUE REFERENCES curriculum.session_plans (id) ON DELETE CASCADE,
    ref             text   NOT NULL,
    title           text   NOT NULL,
    status          text   NOT NULL CHECK (status IN ('DRAFT', 'VALIDATED', 'REVIEWED')),
    status_note     text,
    difficulty      int    NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    minutes         int    NOT NULL,
    body_md         text   NOT NULL,
    refs            jsonb  NOT NULL,   -- [{title, url}]
    code            jsonb  NOT NULL,   -- {"code/X.java": "source"}
    search_tsv      tsvector GENERATED ALWAYS AS (to_tsvector('simple', title || ' ' || body_md)) STORED,
    UNIQUE (version_id, ref)
);
CREATE INDEX lessons_search_idx ON curriculum.lessons USING gin (search_tsv);
