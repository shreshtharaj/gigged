CREATE TABLE feed_post_likes (
    id UUID PRIMARY KEY,
    post_id UUID NOT NULL REFERENCES feed_posts(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_feed_post_likes_post_user UNIQUE (post_id, user_id)
);

CREATE INDEX idx_feed_post_likes_post_id ON feed_post_likes(post_id);

CREATE TABLE feed_post_comments (
    id UUID PRIMARY KEY,
    post_id UUID NOT NULL REFERENCES feed_posts(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_feed_post_comments_post_created ON feed_post_comments(post_id, created_at);

CREATE TABLE feed_post_shares (
    id UUID PRIMARY KEY,
    post_id UUID NOT NULL REFERENCES feed_posts(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_feed_post_shares_post_id ON feed_post_shares(post_id);
