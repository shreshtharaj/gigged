ALTER TABLE inquiry_conversations
    ADD COLUMN application_id UUID;

ALTER TABLE inquiry_conversations
    ADD CONSTRAINT fk_inquiry_conversations_application
        FOREIGN KEY (application_id) REFERENCES gig_applications(id);

CREATE UNIQUE INDEX uq_inquiry_conversations_application_id
    ON inquiry_conversations(application_id)
    WHERE application_id IS NOT NULL;

CREATE TABLE feed_posts (
    id UUID PRIMARY KEY,
    author_id UUID NOT NULL REFERENCES users(id),
    content VARCHAR(2000) NOT NULL,
    post_type VARCHAR(20) NOT NULL,
    event_date DATE,
    media_url VARCHAR(500),
    media_type VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_feed_posts_type CHECK (post_type IN ('UPDATE', 'EVENT')),
    CONSTRAINT ck_feed_posts_event_date CHECK (
        (post_type = 'EVENT' AND event_date IS NOT NULL)
        OR (post_type = 'UPDATE' AND event_date IS NULL)
    )
);

CREATE INDEX idx_feed_posts_created_at ON feed_posts(created_at DESC);
CREATE INDEX idx_feed_posts_author_created_at ON feed_posts(author_id, created_at DESC);

CREATE TABLE user_follows (
    id UUID PRIMARY KEY,
    follower_id UUID NOT NULL REFERENCES users(id),
    followed_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_user_follows_pair UNIQUE (follower_id, followed_id),
    CONSTRAINT ck_user_follows_not_self CHECK (follower_id <> followed_id)
);

CREATE INDEX idx_user_follows_followed_id ON user_follows(followed_id);
