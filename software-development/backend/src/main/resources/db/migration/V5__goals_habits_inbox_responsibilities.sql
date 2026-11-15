-- DailyLife V5: goals and milestones, habits and logs, Life Inbox, life responsibilities,
-- plus the task fields the daily planner and goals use (SADS 5.7: FR-GOAL, FR-HAB, FR-INBOX, FR-RESP, FR-PLAN).

CREATE TABLE goal (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    title       VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    description TEXT,
    target_date DATE,
    status      VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ACHIEVED', 'ARCHIVED')),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_goal_user ON goal (user_id, status);

CREATE TABLE goal_milestone (
    id         UUID PRIMARY KEY,
    goal_id    UUID         NOT NULL REFERENCES goal (id) ON DELETE CASCADE,
    title      VARCHAR(200) NOT NULL CHECK (length(trim(title)) > 0),
    done       BOOLEAN      NOT NULL DEFAULT FALSE,
    done_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_goal_milestone_goal ON goal_milestone (goal_id, created_at);

ALTER TABLE task
    ADD COLUMN goal_id UUID REFERENCES goal (id) ON DELETE SET NULL,
    ADD COLUMN estimated_minutes INT CHECK (estimated_minutes BETWEEN 5 AND 480);
CREATE INDEX ix_task_goal ON task (goal_id) WHERE goal_id IS NOT NULL;
CREATE INDEX ix_task_user_completed ON task (user_id, completed_at) WHERE completed_at IS NOT NULL;

CREATE TABLE habit (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name            VARCHAR(100) NOT NULL CHECK (length(trim(name)) > 0),
    frequency       VARCHAR(10)  NOT NULL DEFAULT 'DAILY' CHECK (frequency IN ('DAILY', 'WEEKLY')),
    target_per_week INT          NOT NULL DEFAULT 7 CHECK (target_per_week BETWEEN 1 AND 7),
    archived        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_habit_user ON habit (user_id, archived);

CREATE TABLE habit_log (
    id       UUID PRIMARY KEY,
    habit_id UUID NOT NULL REFERENCES habit (id) ON DELETE CASCADE,
    log_date DATE NOT NULL,
    CONSTRAINT ux_habit_log UNIQUE (habit_id, log_date)
);

CREATE TABLE inbox_item (
    id             UUID PRIMARY KEY,
    user_id        UUID          NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    text           VARCHAR(1000) NOT NULL CHECK (length(trim(text)) > 0),
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    processed_at   TIMESTAMPTZ,
    converted_type VARCHAR(10) CHECK (converted_type IN ('TASK', 'EVENT', 'NOTE')),
    converted_id   UUID
);
CREATE INDEX ix_inbox_user_open ON inbox_item (user_id, created_at) WHERE processed_at IS NULL;

-- A responsibility (rent, electricity, licence renewal) is backed by a task, so it appears in the
-- task list, on the dashboard and in reminders without separate machinery.
CREATE TABLE responsibility (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    task_id    UUID         REFERENCES task (id) ON DELETE SET NULL,
    name       VARCHAR(200) NOT NULL CHECK (length(trim(name)) > 0),
    category   VARCHAR(20)  NOT NULL DEFAULT 'OTHER'
        CHECK (category IN ('HOUSING', 'UTILITIES', 'TRANSPORT', 'INSURANCE', 'HEALTH', 'SUBSCRIPTION', 'OTHER')),
    amount     NUMERIC(12, 2) CHECK (amount >= 0),
    notes      VARCHAR(1000),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_responsibility_user ON responsibility (user_id);
CREATE INDEX ix_responsibility_task ON responsibility (task_id) WHERE task_id IS NOT NULL;

CREATE TABLE responsibility_history (
    id                UUID PRIMARY KEY,
    responsibility_id UUID        NOT NULL REFERENCES responsibility (id) ON DELETE CASCADE,
    due_at            TIMESTAMPTZ,
    closed_at         TIMESTAMPTZ NOT NULL,
    skipped           BOOLEAN     NOT NULL DEFAULT FALSE
);
CREATE INDEX ix_responsibility_history ON responsibility_history (responsibility_id, closed_at DESC);
