ALTER TABLE target_reservations DROP CONSTRAINT uk_target_reservations_target_slot;

ALTER TABLE target_reservations
    ADD COLUMN active_reservation_blocker TINYINT GENERATED ALWAYS AS (
        CASE
            WHEN status IN ('PENDING', 'APPROVED') THEN 1
            ELSE NULL
        END
    );

CREATE UNIQUE INDEX uk_target_reservations_active_slot
    ON target_reservations (target_id, reservation_date, time_slot, active_reservation_blocker);
