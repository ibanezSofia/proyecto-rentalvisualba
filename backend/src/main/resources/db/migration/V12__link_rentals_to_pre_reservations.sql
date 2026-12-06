ALTER TABLE rentals
    ADD COLUMN pre_reservation_id UUID REFERENCES pre_reservations(id);

CREATE UNIQUE INDEX uk_rentals_pre_reservation_id
    ON rentals(pre_reservation_id)
    WHERE pre_reservation_id IS NOT NULL;
