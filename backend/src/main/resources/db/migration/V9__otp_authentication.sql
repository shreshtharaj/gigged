ALTER TABLE users
    ADD COLUMN phone_number VARCHAR(16),
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN phone_verified BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX users_phone_number_unique
    ON users (phone_number)
    WHERE phone_number IS NOT NULL;

CREATE TABLE otp_challenges (
    id UUID PRIMARY KEY,
    purpose VARCHAR(20) NOT NULL,
    channel VARCHAR(10) NOT NULL,
    destination VARCHAR(254) NOT NULL,
    code_hash VARCHAR(100),
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    user_id UUID REFERENCES users(id),
    registration_name VARCHAR(100),
    registration_email VARCHAR(254),
    registration_phone_number VARCHAR(16),
    registration_password_hash VARCHAR(255),
    registration_role VARCHAR(20),
    CONSTRAINT otp_challenges_purpose_valid CHECK (purpose IN ('REGISTER', 'LOGIN')),
    CONSTRAINT otp_challenges_channel_valid CHECK (channel IN ('EMAIL', 'SMS'))
);

CREATE INDEX otp_challenges_destination_created_idx
    ON otp_challenges (destination, created_at DESC);
