ALTER TABLE gigs ADD COLUMN performance_duration_minutes INTEGER;
ALTER TABLE gigs ADD COLUMN venue_details VARCHAR(300);
ALTER TABLE gigs ADD COLUMN equipment_notes VARCHAR(1500);
ALTER TABLE gigs ADD COLUMN payment_terms VARCHAR(1500);
ALTER TABLE gigs ADD COLUMN response_deadline DATE;
