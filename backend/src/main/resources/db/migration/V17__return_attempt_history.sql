ALTER TABLE return_operations
    RENAME COLUMN completed_at TO recorded_at;

ALTER TABLE return_operations
    DROP CONSTRAINT IF EXISTS return_operations_rental_item_id_key,
    ALTER COLUMN functioning DROP NOT NULL,
    ALTER COLUMN accessories_complete DROP NOT NULL,
    ALTER COLUMN new_physical_damage DROP NOT NULL,
    ADD COLUMN received BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN destination_status VARCHAR(30),
    ADD COLUMN technical_status VARCHAR(40),
    ADD COLUMN destination_zone_id UUID REFERENCES location_zones(id);

CREATE UNIQUE INDEX uk_return_operations_received_item
    ON return_operations(rental_item_id)
    WHERE received = TRUE;

CREATE INDEX idx_return_operations_received_item
    ON return_operations(rental_item_id, recorded_at DESC);