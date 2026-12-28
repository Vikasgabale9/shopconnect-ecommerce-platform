CREATE TABLE event_outbox (
 id UUID PRIMARY KEY,
 event_id UUID NOT NULL UNIQUE,
 topic VARCHAR(180) NOT NULL,
 message_key VARCHAR(180) NOT NULL,
 event_json TEXT NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PUBLISHED','DEAD')),
 attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
 next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
 last_error VARCHAR(1000),
 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
 published_at TIMESTAMPTZ
);
CREATE INDEX idx_outbox_due ON event_outbox(status,next_attempt_at,created_at);

CREATE TABLE event_inbox (event_id UUID PRIMARY KEY, processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW());
