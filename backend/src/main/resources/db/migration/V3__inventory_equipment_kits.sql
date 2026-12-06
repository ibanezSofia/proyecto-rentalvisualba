CREATE SEQUENCE IF NOT EXISTS equipment_code_seq START WITH 1;
CREATE SEQUENCE IF NOT EXISTS kit_code_seq START WITH 1;

CREATE TABLE IF NOT EXISTS location_zones (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS equipment (
    id UUID PRIMARY KEY,
    equipment_code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(80) NOT NULL,
    daily_price NUMERIC(12,2) NOT NULL CHECK (daily_price >= 0),
    location_zone_id UUID NOT NULL REFERENCES location_zones(id),
    location_status VARCHAR(30) NOT NULL CHECK (location_status IN ('IN_DEPOT','RENTED','IN_WORKSHOP')),
    technical_status VARCHAR(40) NOT NULL CHECK (technical_status IN ('OPTIMAL','IN_REPAIR','UNDER_TECHNICAL_REVIEW')),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS kits (
    id UUID PRIMARY KEY,
    kit_code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    daily_price NUMERIC(12,2) NOT NULL CHECK (daily_price >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS kit_components (
    kit_id UUID NOT NULL REFERENCES kits(id) ON DELETE CASCADE,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    PRIMARY KEY (kit_id, equipment_id)
);

CREATE INDEX IF NOT EXISTS idx_equipment_category ON equipment(category);
CREATE INDEX IF NOT EXISTS idx_equipment_location_status ON equipment(location_status);
CREATE INDEX IF NOT EXISTS idx_equipment_technical_status ON equipment(technical_status);
CREATE INDEX IF NOT EXISTS idx_equipment_location_zone ON equipment(location_zone_id);
CREATE INDEX IF NOT EXISTS idx_kit_components_equipment ON kit_components(equipment_id);

INSERT INTO location_zones (id, name, active, created_at, updated_at)
VALUES
    ('00000000-0000-0000-0000-000000000001', 'Estante A1', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000002', 'Galpón fondo', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000003', 'Taller técnico', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (name) DO NOTHING;
