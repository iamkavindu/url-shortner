-- [jooq ignore start]
CREATE UNIQUE INDEX uq_active_url_per_owner
    ON url_mapping (owner_id, original_url)
    WHERE status = 'ACTIVE';
-- [jooq ignore stop]
