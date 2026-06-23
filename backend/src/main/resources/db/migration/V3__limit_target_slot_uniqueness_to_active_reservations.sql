ALTER TABLE target_reservations
    DROP INDEX uk_target_reservations_target_slot,
    ADD COLUMN active_reservation_blocker TINYINT
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('PENDING', 'APPROVED') THEN 1
                ELSE NULL
            END
        ) STORED,
    ADD UNIQUE INDEX uk_target_reservations_active_slot (
        target_id,
        reservation_date,
        time_slot,
        active_reservation_blocker
    );
