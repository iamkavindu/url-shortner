CREATE TABLE click_event (
    id         BIGSERIAL     NOT NULL PRIMARY KEY,
    short_code VARCHAR(20)   NOT NULL,
    clicked_at TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    referrer   VARCHAR(2048),
    user_agent VARCHAR(1024)
);

CREATE INDEX idx_click_event_short_code ON click_event (short_code);
