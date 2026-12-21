ALTER TABLE artist_profiles ADD COLUMN username VARCHAR(30);

DO $$
DECLARE
    artist RECORD;
    base_username TEXT;
    candidate_username TEXT;
    suffix INTEGER;
BEGIN
    FOR artist IN SELECT id, display_name FROM artist_profiles ORDER BY id LOOP
        base_username := trim(both '._' from regexp_replace(lower(artist.display_name), '[^a-z0-9._]+', '_', 'g'));
        IF length(base_username) < 3 THEN
            base_username := 'artist_' || base_username;
        END IF;
        base_username := left(base_username, 30);
        candidate_username := base_username;
        suffix := 1;

        WHILE EXISTS (
            SELECT 1
            FROM artist_profiles
            WHERE lower(username) = lower(candidate_username)
        ) LOOP
            suffix := suffix + 1;
            candidate_username := left(base_username, 29 - length(suffix::text)) || '_' || suffix::text;
        END LOOP;

        UPDATE artist_profiles SET username = candidate_username WHERE id = artist.id;
    END LOOP;
END;
$$;

ALTER TABLE artist_profiles ALTER COLUMN username SET NOT NULL;
CREATE UNIQUE INDEX uq_artist_profiles_username_lower ON artist_profiles (lower(username));
