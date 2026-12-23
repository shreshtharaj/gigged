CREATE TABLE feed_stories (
    id UUID PRIMARY KEY,
    author_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    media_key VARCHAR(100) NOT NULL,
    media_type VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_feed_stories_expiration CHECK (expires_at > created_at)
);

CREATE INDEX idx_feed_stories_author_expires_created
    ON feed_stories(author_id, expires_at, created_at);

CREATE INDEX idx_feed_stories_expires_at
    ON feed_stories(expires_at);
