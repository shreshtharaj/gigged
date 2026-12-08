CREATE TABLE users (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE revoked_tokens (
    token_id VARCHAR(36) PRIMARY KEY,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE artist_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id),
    display_name VARCHAR(100) NOT NULL,
    category VARCHAR(80) NOT NULL,
    city VARCHAR(100) NOT NULL,
    bio VARCHAR(1500) NOT NULL,
    starting_price_paise BIGINT,
    open_to_collaboration BOOLEAN NOT NULL,
    collaboration_city VARCHAR(100),
    travel_radius_km INTEGER,
    collaboration_note VARCHAR(500),
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE artist_profile_genres (profile_id UUID NOT NULL REFERENCES artist_profiles(id), genre VARCHAR(80) NOT NULL, display_order INTEGER);
CREATE TABLE artist_profile_instruments (profile_id UUID NOT NULL REFERENCES artist_profiles(id), instrument VARCHAR(80) NOT NULL, display_order INTEGER);
CREATE TABLE artist_profile_roles_sought (profile_id UUID NOT NULL REFERENCES artist_profiles(id), role_name VARCHAR(80) NOT NULL, display_order INTEGER);
CREATE TABLE artist_profile_styles_sought (profile_id UUID NOT NULL REFERENCES artist_profiles(id), style VARCHAR(80) NOT NULL, display_order INTEGER);
CREATE TABLE artist_profile_sample_links (profile_id UUID NOT NULL REFERENCES artist_profiles(id), sample_link VARCHAR(500) NOT NULL, display_order INTEGER);
CREATE TABLE artist_profile_available_dates (profile_id UUID NOT NULL REFERENCES artist_profiles(id), available_date DATE NOT NULL, display_order INTEGER);

CREATE TABLE gigs (
    id UUID PRIMARY KEY,
    host_id UUID NOT NULL REFERENCES users(id),
    title VARCHAR(150) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    category VARCHAR(80) NOT NULL,
    event_date DATE NOT NULL,
    city VARCHAR(100) NOT NULL,
    description VARCHAR(3000) NOT NULL,
    budget_min_paise BIGINT,
    budget_max_paise BIGINT,
    status VARCHAR(20) NOT NULL,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE gig_applications (
    id UUID PRIMARY KEY,
    gig_id UUID NOT NULL REFERENCES gigs(id),
    artist_profile_id UUID NOT NULL REFERENCES artist_profiles(id),
    quoted_price_paise BIGINT,
    note VARCHAR(1500),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE bookings (
    id UUID PRIMARY KEY,
    host_id UUID NOT NULL REFERENCES users(id),
    artist_profile_id UUID NOT NULL REFERENCES artist_profiles(id),
    gig_id UUID REFERENCES gigs(id),
    event_date DATE NOT NULL,
    location VARCHAR(200) NOT NULL,
    proposed_price_paise BIGINT,
    currency VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL,
    status_reason VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE booking_status_history (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id),
    status VARCHAR(20) NOT NULL,
    reason VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE artist_availability_blocks (
    id UUID PRIMARY KEY,
    artist_profile_id UUID NOT NULL REFERENCES artist_profiles(id),
    blocked_date DATE NOT NULL,
    UNIQUE (artist_profile_id, blocked_date)
);

CREATE TABLE artist_conversations (
    id UUID PRIMARY KEY,
    artist_one_id UUID NOT NULL REFERENCES users(id),
    artist_two_id UUID NOT NULL REFERENCES users(id),
    purpose VARCHAR(30) NOT NULL,
    role_sought VARCHAR(80),
    preferred_style VARCHAR(80),
    proposed_date DATE,
    city VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (artist_one_id, artist_two_id)
);

CREATE TABLE artist_messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL REFERENCES artist_conversations(id),
    sender_id UUID NOT NULL REFERENCES users(id),
    body VARCHAR(2000) NOT NULL,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE booking_reviews (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL UNIQUE REFERENCES bookings(id),
    host_id UUID NOT NULL REFERENCES users(id),
    rating INTEGER NOT NULL,
    comment VARCHAR(1500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE content_reports (
    id UUID PRIMARY KEY,
    reporter_id UUID NOT NULL REFERENCES users(id),
    target_type VARCHAR(30) NOT NULL,
    target_id UUID NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    resolution_note VARCHAR(1000),
    resolved_by_id UUID REFERENCES users(id),
    resolved_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
