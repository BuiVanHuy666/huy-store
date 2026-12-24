CREATE TABLE notification (
    id          UUID         PRIMARY KEY,
    user_id     VARCHAR(100) NOT NULL,
    order_id    UUID,
    type        VARCHAR(50)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    message     VARCHAR(500) NOT NULL,
    event_id    UUID         NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_notification_user ON notification (user_id, created_at DESC);
