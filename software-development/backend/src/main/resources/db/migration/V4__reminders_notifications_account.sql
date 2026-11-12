-- DailyLife V4: reminders, notifications, account restore tokens (SADS 8.2, 8.4, 10)

CREATE TABLE reminder (
    id               UUID PRIMARY KEY,
    user_id          UUID        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    task_id          UUID        REFERENCES task (id) ON DELETE CASCADE,
    event_id         UUID        REFERENCES event (id) ON DELETE CASCADE,
    offset_minutes   INTEGER     CHECK (offset_minutes BETWEEN 0 AND 10080),
    remind_at        TIMESTAMPTZ NOT NULL,
    occurrence_start TIMESTAMPTZ,
    status           VARCHAR(10) NOT NULL DEFAULT 'PENDING'
                     CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'FAILED', 'MISSED', 'CANCELLED')),
    attempts         INTEGER     NOT NULL DEFAULT 0,
    next_attempt_at  TIMESTAMPTZ,
    picked_at        TIMESTAMPTZ,
    accepted_at      TIMESTAMPTZ,
    last_error       VARCHAR(200),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- BR-10: exactly one of task or event
    CONSTRAINT ck_reminder_target CHECK ((task_id IS NULL) <> (event_id IS NULL))
);
CREATE INDEX ix_reminder_due ON reminder (remind_at) WHERE status = 'PENDING';
CREATE INDEX ix_reminder_user ON reminder (user_id, status, remind_at);
CREATE INDEX ix_reminder_task ON reminder (task_id);
CREATE INDEX ix_reminder_event ON reminder (event_id);

CREATE TABLE notification (
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    reminder_id   UUID         REFERENCES reminder (id) ON DELETE SET NULL,
    channel       VARCHAR(10)  NOT NULL CHECK (channel IN ('IN_APP', 'EMAIL', 'PUSH')),
    title         VARCHAR(200) NOT NULL,
    body          VARCHAR(500),
    link_type     VARCHAR(10),
    link_id       UUID,
    scheduled_for TIMESTAMPTZ,
    read_at       TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Duplicate prevention (SADS 8.2): one notification per reminder, channel and scheduled time
CREATE UNIQUE INDEX ux_notification_delivery ON notification (reminder_id, channel, scheduled_for)
    WHERE reminder_id IS NOT NULL;
CREATE INDEX ix_notification_user ON notification (user_id, channel, read_at, created_at DESC);

-- Restore-account links (SADS 8.4) reuse the single-use token table
ALTER TABLE password_reset_token ADD COLUMN purpose VARCHAR(20) NOT NULL DEFAULT 'PASSWORD_RESET'
    CHECK (purpose IN ('PASSWORD_RESET', 'ACCOUNT_RESTORE'));
