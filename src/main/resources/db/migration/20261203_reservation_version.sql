BEGIN;
ALTER TABLE hospital_reservations ADD COLUMN version bigint NOT NULL DEFAULT 0;
COMMIT;
