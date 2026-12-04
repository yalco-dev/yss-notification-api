-- One row per consumed event: deduplication + delivery log. The verification code is never stored.
CREATE TABLE email_delivery (
    id          UUID         PRIMARY KEY,
    event_id    UUID         NOT NULL,
    event_type  VARCHAR(100) NOT NULL,
    user_id     UUID         NOT NULL,
    recipient   VARCHAR(254) NOT NULL,
    status      VARCHAR(16)  NOT NULL,
    attempts    INT          NOT NULL DEFAULT 0,
    last_error  VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    sent_at     TIMESTAMPTZ,
    version     BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT ux_email_delivery_event UNIQUE (event_id),   -- the deduplication guarantee
    CONSTRAINT ck_email_delivery_status
        CHECK (status IN ('PENDING', 'RETRYING', 'SENT', 'EXPIRED', 'FAILED'))
);

CREATE INDEX ix_email_delivery_user ON email_delivery (user_id);
CREATE INDEX ix_email_delivery_created_at ON email_delivery (created_at);   -- retention cleanup
