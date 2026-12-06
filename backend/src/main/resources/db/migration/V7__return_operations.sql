CREATE TABLE return_operations (
    id UUID PRIMARY KEY,
    rental_item_id UUID NOT NULL UNIQUE REFERENCES rental_items(id),
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    performed_by UUID NOT NULL REFERENCES employees(id),
    functioning BOOLEAN NOT NULL,
    accessories_complete BOOLEAN NOT NULL,
    new_physical_damage BOOLEAN NOT NULL,
    observations VARCHAR(1000),
    completed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_return_operations_equipment_id ON return_operations(equipment_id);
CREATE INDEX idx_return_operations_completed_at ON return_operations(completed_at);
