CREATE TABLE IF NOT EXISTS pre_reservations (
    id UUID PRIMARY KEY,
    client_id UUID NOT NULL REFERENCES clients(id),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
        CHECK (status IN ('PENDIENTE', 'AUTORIZADA', 'RECHAZADA')),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL CHECK (end_date >= start_date),
    total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS pre_reservation_items (
    id UUID PRIMARY KEY,
    pre_reservation_id UUID NOT NULL REFERENCES pre_reservations(id) ON DELETE CASCADE,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    daily_price NUMERIC(12,2) NOT NULL CHECK (daily_price >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_pre_reservation_items_reservation_equipment
        UNIQUE (pre_reservation_id, equipment_id)
);

CREATE INDEX IF NOT EXISTS idx_pre_reservations_status_start_date
    ON pre_reservations(status, start_date);
CREATE INDEX IF NOT EXISTS idx_pre_reservation_items_equipment_id
    ON pre_reservation_items(equipment_id);

-- Demo requests linked to the demo clients/equipment created by V6.
INSERT INTO pre_reservations (
    id, client_id, status, start_date, end_date, total_amount, created_at, updated_at
)
VALUES
    (
        '00000000-0000-0000-0000-000000000501',
        '00000000-0000-0000-0000-000000000101',
        'PENDIENTE',
        CURRENT_DATE + 10,
        CURRENT_DATE + 12,
        132000.00,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        '00000000-0000-0000-0000-000000000502',
        '00000000-0000-0000-0000-000000000102',
        'PENDIENTE',
        CURRENT_DATE + 14,
        CURRENT_DATE + 15,
        46000.00,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    )
ON CONFLICT DO NOTHING;

INSERT INTO pre_reservation_items (
    id, pre_reservation_id, equipment_id, daily_price, created_at, updated_at
)
VALUES
    (
        '00000000-0000-0000-0000-000000000601',
        '00000000-0000-0000-0000-000000000501',
        '00000000-0000-0000-0000-000000000201',
        42000.00,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        '00000000-0000-0000-0000-000000000602',
        '00000000-0000-0000-0000-000000000501',
        '00000000-0000-0000-0000-000000000202',
        24000.00,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        '00000000-0000-0000-0000-000000000603',
        '00000000-0000-0000-0000-000000000502',
        '00000000-0000-0000-0000-000000000203',
        46000.00,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    )
ON CONFLICT DO NOTHING;
