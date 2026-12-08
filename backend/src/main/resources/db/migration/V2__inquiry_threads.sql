CREATE TABLE inquiry_conversations (
    id UUID PRIMARY KEY,
    host_id UUID NOT NULL REFERENCES users(id),
    artist_profile_id UUID NOT NULL REFERENCES artist_profiles(id),
    gig_id UUID REFERENCES gigs(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_inquiry_conversations_host ON inquiry_conversations(host_id);
CREATE INDEX idx_inquiry_conversations_artist_profile ON inquiry_conversations(artist_profile_id);

CREATE TABLE inquiry_messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL REFERENCES inquiry_conversations(id),
    sender_id UUID NOT NULL REFERENCES users(id),
    body VARCHAR(2000) NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_inquiry_messages_conversation_sent ON inquiry_messages(conversation_id, sent_at);
