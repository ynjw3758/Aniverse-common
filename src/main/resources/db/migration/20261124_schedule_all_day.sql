BEGIN;
ALTER TABLE pet_schedules ADD COLUMN all_day boolean;
UPDATE pet_schedules SET all_day = (scheduled_time IS NULL);
UPDATE pet_schedules
SET scheduled_at = (scheduled_date + scheduled_time) AT TIME ZONE time_zone
WHERE scheduled_time IS NOT NULL AND scheduled_at IS NULL;
UPDATE pet_schedules SET scheduled_date = NULL WHERE all_day = false;
ALTER TABLE pet_schedules
    ALTER COLUMN all_day SET NOT NULL,
    ALTER COLUMN scheduled_date DROP NOT NULL,
    ADD CONSTRAINT ck_schedule_date_or_instant CHECK (
        (all_day AND scheduled_date IS NOT NULL AND scheduled_at IS NULL)
        OR (NOT all_day AND scheduled_date IS NULL AND scheduled_at IS NOT NULL)
    );
COMMIT;
