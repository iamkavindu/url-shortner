CREATE TABLE url_mapping (
    id           BIGSERIAL    NOT NULL PRIMARY KEY,
    short_code   VARCHAR(20),
    original_url TEXT         NOT NULL,
    owner_id     UUID         NOT NULL REFERENCES users (id),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expires_at   DATE,
    click_count  BIGINT       NOT NULL DEFAULT 0,
    status       VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT url_mapping_short_code_key UNIQUE (short_code)
);

CREATE INDEX idx_url_mapping_short_code ON url_mapping (short_code);
CREATE INDEX idx_url_mapping_owner_id   ON url_mapping (owner_id);
