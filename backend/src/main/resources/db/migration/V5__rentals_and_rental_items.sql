CREATE TABLE rentals (
    id UUID PRIMARY KEY,
    client_id UUID NOT NULL REFERENCES clients(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL CHECK (end_date >= start_date),
    total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE rental_items (
    id UUID PRIMARY KEY,
    rental_id UUID NOT NULL REFERENCES rentals(id) ON DELETE CASCADE,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    daily_price NUMERIC(12,2) NOT NULL CHECK (daily_price >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_rental_items_rental_equipment UNIQUE (rental_id, equipment_id)
);

CREATE INDEX idx_rentals_status_start_date ON rentals(status, start_date);
CREATE INDEX idx_rental_items_equipment_id ON rental_items(equipment_id);
