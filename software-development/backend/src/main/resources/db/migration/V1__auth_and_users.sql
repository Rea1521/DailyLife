-- DailyLife V1: identity, settings and sessions (SADS Section 10)

CREATE TABLE app_user (
    id            UUID PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
                  CHECK (status IN ('ACTIVE', 'PENDING_DELETION')),
    deleted_at    TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_app_user_email ON app_user (lower(email));

CREATE TABLE user_settings (
    user_id                  UUID PRIMARY KEY REFERENCES app_user (id) ON DELETE CASCADE,
    timezone                 VARCHAR(64) NOT NULL DEFAULT 'Africa/Johannesburg',
    theme                    VARCHAR(10) NOT NULL DEFAULT 'SYSTEM'
                             CHECK (theme IN ('LIGHT', 'DARK', 'SYSTEM')),
    push_enabled             BOOLEAN     NOT NULL DEFAULT TRUE,
    email_enabled            BOOLEAN     NOT NULL DEFAULT TRUE,
    default_reminder_minutes INTEGER     NOT NULL DEFAULT 30
                             CHECK (default_reminder_minutes BETWEEN 0 AND 10080)
);

CREATE TABLE refresh_token (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    family_id  UUID        NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_token_user ON refresh_token (user_id);
CREATE INDEX ix_refresh_token_family ON refresh_token (family_id);

CREATE TABLE password_reset_token (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_password_reset_token_user ON password_reset_token (user_id);

-- Proof of deletion, not linked to any user row (SADS 8.4)
CREATE TABLE deletion_ledger (
    email_hash VARCHAR(64) PRIMARY KEY,
    deleted_at TIMESTAMPTZ NOT NULL
);
