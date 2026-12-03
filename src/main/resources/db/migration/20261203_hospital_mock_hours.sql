BEGIN;
CREATE TABLE hospital_reservation_policy (
    hospital_id bigint PRIMARY KEY REFERENCES hospitals(hospital_id),
    open_time time NOT NULL,
    close_time time NOT NULL,
    break_start time NOT NULL,
    break_end time NOT NULL,
    last_booking_time time NOT NULL,
    slot_minutes integer NOT NULL CHECK (slot_minutes > 0),
    time_zone varchar(64) NOT NULL,
    is_mock boolean NOT NULL DEFAULT false,
    CHECK (open_time < break_start AND break_start < break_end AND break_end < close_time),
    CHECK (last_booking_time >= open_time AND last_booking_time < close_time)
);
INSERT INTO hospital_reservation_policy (hospital_id,open_time,close_time,break_start,break_end,last_booking_time,slot_minutes,time_zone,is_mock)
SELECT hospital_id, TIME '10:00', TIME '19:00', TIME '12:00', TIME '13:00', TIME '18:00', 30, 'Asia/Seoul', true
FROM hospitals WHERE is_mock AND deleted_at IS NULL;
-- Active requests occupy one mock time slot, including while awaiting confirmation.
CREATE UNIQUE INDEX uq_hospital_active_slot ON hospital_reservations(hospital_id, requested_at)
WHERE deleted_at IS NULL AND status IN ('PENDING', 'CONFIRMED');
COMMIT;
