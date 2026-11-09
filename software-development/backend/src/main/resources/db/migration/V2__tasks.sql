-- DailyLife V2: task categories and tasks, including subtasks and rolling recurrence (SADS 8.1, 8.3, 10)

CREATE TABLE task_category (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name       VARCHAR(50) NOT NULL,
    color      VARCHAR(7),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_task_category_user_name ON task_category (user_id, lower(name));

CREATE TABLE task (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    category_id      UUID         REFERENCES task_category (id) ON DELETE SET NULL,
    parent_task_id   UUID         REFERENCES task (id) ON DELETE CASCADE,
    series_id        UUID,
    title            VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    description      TEXT,
    priority         VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    status           VARCHAR(15)  NOT NULL DEFAULT 'TODO'
                     CHECK (status IN ('TODO', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    due_at           TIMESTAMPTZ,
    rrule            VARCHAR(255),
    timezone         VARCHAR(64),
    series_start     TIMESTAMPTZ,
    occurrence_index INTEGER      NOT NULL DEFAULT 1,
    skipped          BOOLEAN      NOT NULL DEFAULT FALSE,
    completed_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    search_vector    TSVECTOR GENERATED ALWAYS AS
                     (to_tsvector('simple', coalesce(title, '') || ' ' || coalesce(description, ''))) STORED,
    -- A recurring task needs a due date, a timezone and a series anchor
    CONSTRAINT ck_task_recurrence CHECK (rrule IS NULL OR (due_at IS NOT NULL AND timezone IS NOT NULL
                                                           AND series_start IS NOT NULL AND series_id IS NOT NULL)),
    CONSTRAINT ck_task_completed CHECK ((status = 'COMPLETED') = (completed_at IS NOT NULL))
);
CREATE INDEX ix_task_user_status_due ON task (user_id, status, due_at);
CREATE INDEX ix_task_user_category ON task (user_id, category_id);
CREATE INDEX ix_task_parent ON task (parent_task_id);
CREATE INDEX ix_task_series ON task (series_id);
CREATE INDEX ix_task_search ON task USING GIN (search_vector);
