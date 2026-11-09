-- DailyLife V3: calendar events (with recurrence exceptions), task-event links, notes (SADS 8.3, 10)

CREATE TABLE event (
    id                   UUID PRIMARY KEY,
    user_id              UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    -- Set on an exception row: the series it overrides; recurrence_id is that occurrence's original start
    recurrence_parent_id UUID         REFERENCES event (id) ON DELETE CASCADE,
    recurrence_id        TIMESTAMPTZ,
    title                VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    description          TEXT,
    location             VARCHAR(200),
    start_at             TIMESTAMPTZ  NOT NULL,
    end_at               TIMESTAMPTZ  NOT NULL,
    all_day              BOOLEAN      NOT NULL DEFAULT FALSE,
    timezone             VARCHAR(64)  NOT NULL,
    rrule                VARCHAR(255),
    cancelled            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_event_times CHECK (end_at > start_at),
    CONSTRAINT ck_event_exception CHECK ((recurrence_parent_id IS NULL) = (recurrence_id IS NULL)),
    CONSTRAINT ck_event_exception_no_rrule CHECK (recurrence_parent_id IS NULL OR rrule IS NULL)
);
CREATE INDEX ix_event_user_start ON event (user_id, start_at, end_at);
CREATE INDEX ix_event_user_rrule ON event (user_id) WHERE rrule IS NOT NULL;
CREATE UNIQUE INDEX ux_event_exception ON event (recurrence_parent_id, recurrence_id)
    WHERE recurrence_parent_id IS NOT NULL;

CREATE TABLE task_event_link (
    task_id  UUID NOT NULL REFERENCES task (id) ON DELETE CASCADE,
    event_id UUID NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    PRIMARY KEY (task_id, event_id)
);
CREATE INDEX ix_task_event_link_event ON task_event_link (event_id);

CREATE TABLE note (
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    title         VARCHAR(200) NOT NULL DEFAULT '',
    content       TEXT         NOT NULL DEFAULT '',
    pinned        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    search_vector TSVECTOR GENERATED ALWAYS AS (to_tsvector('simple', title || ' ' || content)) STORED,
    CONSTRAINT ck_note_not_empty CHECK (length(trim(title)) > 0 OR length(trim(content)) > 0)
);
CREATE INDEX ix_note_user_pinned_updated ON note (user_id, pinned DESC, updated_at DESC);
CREATE INDEX ix_note_search ON note USING GIN (search_vector);
