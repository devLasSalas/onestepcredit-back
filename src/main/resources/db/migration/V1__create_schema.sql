CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    full_name     VARCHAR(120) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role  CHECK (role IN ('ADMIN', 'COMMERCIAL'))
);

CREATE TABLE credits (
    id                  UUID           PRIMARY KEY,
    client_name         VARCHAR(80)    NOT NULL,
    client_document     VARCHAR(15)    NOT NULL,
    amount              NUMERIC(15, 2) NOT NULL,

    interest_rate       NUMERIC(5, 2)  NOT NULL,
    term_months         INTEGER        NOT NULL,
    commercial_name     VARCHAR(80)    NOT NULL,
    status              VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    notification_status VARCHAR(20)    NOT NULL DEFAULT 'QUEUED',
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_credits_amount   CHECK (amount >= 100000 AND amount <= 500000000),
    CONSTRAINT ck_credits_rate     CHECK (interest_rate >= 0.1 AND interest_rate <= 100),
    CONSTRAINT ck_credits_term     CHECK (term_months >= 1 AND term_months <= 120),
    CONSTRAINT ck_credits_document CHECK (client_document ~ '^[0-9]{6,15}$'),
    CONSTRAINT ck_credits_status   CHECK (status IN ('PENDING', 'ACTIVE', 'PAID', 'REJECTED')),
    CONSTRAINT ck_credits_notif    CHECK (notification_status IN ('QUEUED', 'SENT', 'FAILED'))
);

CREATE INDEX idx_credits_created_at      ON credits (created_at DESC);
CREATE INDEX idx_credits_amount          ON credits (amount DESC);
CREATE INDEX idx_credits_client_document ON credits (client_document);

CREATE INDEX idx_credits_client_name_lower     ON credits (LOWER(client_name));
CREATE INDEX idx_credits_commercial_name_lower ON credits (LOWER(commercial_name));

CREATE TABLE credit_notifications (
    id         UUID         PRIMARY KEY,
    credit_id  UUID         NOT NULL,
    recipient  VARCHAR(160) NOT NULL,
    status     VARCHAR(20)  NOT NULL DEFAULT 'QUEUED',
    attempts   INTEGER      NOT NULL DEFAULT 0,
    last_error VARCHAR(500),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    sent_at    TIMESTAMPTZ,

    CONSTRAINT fk_notifications_credit FOREIGN KEY (credit_id)
        REFERENCES credits (id) ON DELETE CASCADE,
    CONSTRAINT ck_notifications_status CHECK (status IN ('QUEUED', 'SENT', 'FAILED'))
);

CREATE INDEX idx_notifications_status ON credit_notifications (status, created_at);
CREATE INDEX idx_notifications_credit ON credit_notifications (credit_id);
