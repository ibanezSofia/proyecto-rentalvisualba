-- Importación del libro Caso 4 Audiovisual_Rental_Datos_Equipos.xlsx.
-- Los valores USD y los datos originales se conservan en tablas de staging.
-- La aplicación actual muestra todos los precios operativos como ARS.

INSERT INTO location_zones (id, name, active, created_at, updated_at)
VALUES
    ('00000000-0000-0000-0000-000000000011', 'Estuche rígido 3', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000012', 'Valija Mics', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000013', 'Rack sonido', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000014', 'Caja luces 1', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000015', 'Pared Grip', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000016', 'Valija inalámbricos', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000017', 'Estante B3', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000018', 'Patio techado', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (name) DO NOTHING;

CREATE TABLE excel_equipment_import (
    source_row SMALLINT PRIMARY KEY,
    source_code VARCHAR(32) NOT NULL,
    equipment_code VARCHAR(32) NOT NULL,
    source_name VARCHAR(200) NOT NULL,
    source_category VARCHAR(80) NOT NULL,
    equipment_category VARCHAR(80) NOT NULL,
    source_daily_price VARCHAR(40) NOT NULL,
    daily_price NUMERIC(12,2) NOT NULL,
    price_currency CHAR(3) NOT NULL CHECK (price_currency IN ('ARS', 'USD')),
    replacement_value_usd NUMERIC(12,2) NOT NULL,
    source_status VARCHAR(100) NOT NULL,
    location_name VARCHAR(160) NOT NULL,
    location_status VARCHAR(30) NOT NULL,
    technical_status VARCHAR(40) NOT NULL,
    equipment_id UUID REFERENCES equipment(id),
    differences TEXT
);

INSERT INTO excel_equipment_import (
    source_row, source_code, equipment_code, source_name, source_category,
    equipment_category, source_daily_price, daily_price, price_currency,
    replacement_value_usd, source_status, location_name, location_status,
    technical_status
)
VALUES
    (2, 'EQ-001', 'EQ-001', 'Sony Alpha A7 III', 'Cámaras', 'Cámaras', '$35.000', 35000.00, 'ARS', 1800.00, 'Disponible', 'Estante A1', 'IN_DEPOT', 'OPTIMAL'),
    (3, 'EQ001', 'EQ-011', 'SONY A7 III (Cuerpo)', 'camaras', 'Cámaras', '35000', 35000.00, 'ARS', 1800.00, 'Disponible', 'Estante A1', 'IN_DEPOT', 'OPTIMAL'),
    (4, 'EQ-002', 'EQ-002', 'Lente 24-70mm f/2.8 GM', 'Lentes / Óptica', 'Óptica', 'U$S 25.00', 25.00, 'USD', 1200.00, 'En uso', 'Estuche rígido 3', 'RENTED', 'OPTIMAL'),
    (5, '003', 'EQ-003', 'Consola Behringer X32', 'Sonido', 'Sonido', '$45.000', 45000.00, 'ARS', 2500.00, 'Cable pelado (revisar)', 'Galpón fondo', 'IN_DEPOT', 'UNDER_TECHNICAL_REVIEW'),
    (6, 'EQ-004', 'EQ-004', 'Micrófono Shure SM58', 'Sonido / Mic', 'Sonido', '8500', 8500.00, 'ARS', 150.00, 'Disponible', 'Valija Mics', 'IN_DEPOT', 'OPTIMAL'),
    (7, 'EQ-005', 'EQ-005', $bafle$Bafle Activo RCF 15''$bafle$, 'Sonido', 'Sonido', '$ 28.000,00', 28000.00, 'ARS', 900.00, 'Anda bien pero falta una perilla', 'Rack sonido', 'IN_DEPOT', 'UNDER_TECHNICAL_REVIEW'),
    (8, 'EQ-005', 'EQ-012', 'Bafle RCF 15', 'Audio', 'Sonido', 'U$S 22', 22.00, 'USD', 900.00, 'Roto / En taller', 'Taller técnico', 'IN_WORKSHOP', 'IN_REPAIR'),
    (9, 'EQ-006', 'EQ-006', 'Tacho LED RGBW 18x18', 'Iluminación', 'Iluminación', '6500', 6500.00, 'ARS', 200.00, 'Disponible', 'Caja luces 1', 'IN_DEPOT', 'OPTIMAL'),
    (10, '007', 'EQ-007', 'Trípode Manfrotto 504HD', 'Accesorios / Grip', 'Accesorios', '$ 12.000', 12000.00, 'ARS', 450.00, 'Disponible con detalle', 'Pared Grip', 'IN_DEPOT', 'UNDER_TECHNICAL_REVIEW'),
    (11, 'EQ-008', 'EQ-008', 'Micrófono Corbatero Sennheiser', 'Sonido', 'Sonido', '18500', 18500.00, 'ARS', 600.00, 'Le falta la tapita de pila', 'Valija inalámbricos', 'IN_DEPOT', 'UNDER_TECHNICAL_REVIEW'),
    (12, 'EQ-009', 'EQ-009', 'Panel LED Godox SL60W', 'Iluminación', 'Iluminación', '15000', 15000.00, 'ARS', 250.00, 'Disponible', 'Estante B3', 'IN_DEPOT', 'OPTIMAL'),
    (13, '10', 'EQ-010', 'Generador Honda 3000W', 'Energía', 'Energía', '$ 55.000', 55000.00, 'ARS', 1500.00, 'En mantenimiento', 'Patio techado', 'IN_WORKSHOP', 'IN_REPAIR');

INSERT INTO equipment (
    id, equipment_code, name, category, daily_price, location_zone_id,
    location_status, technical_status, version, created_at, updated_at
)
SELECT
    CASE source_row
        WHEN 2 THEN '00000000-0000-0000-0000-000000000501'::uuid
        WHEN 3 THEN '00000000-0000-0000-0000-000000000502'::uuid
        WHEN 4 THEN '00000000-0000-0000-0000-000000000503'::uuid
        WHEN 5 THEN '00000000-0000-0000-0000-000000000504'::uuid
        WHEN 6 THEN '00000000-0000-0000-0000-000000000505'::uuid
        WHEN 7 THEN '00000000-0000-0000-0000-000000000506'::uuid
        WHEN 8 THEN '00000000-0000-0000-0000-000000000507'::uuid
        WHEN 9 THEN '00000000-0000-0000-0000-000000000508'::uuid
        WHEN 10 THEN '00000000-0000-0000-0000-000000000509'::uuid
        WHEN 11 THEN '00000000-0000-0000-0000-000000000510'::uuid
        WHEN 12 THEN '00000000-0000-0000-0000-000000000511'::uuid
        WHEN 13 THEN '00000000-0000-0000-0000-000000000512'::uuid
    END,
    source.equipment_code,
    source.source_name,
    source.equipment_category,
    source.daily_price,
    zone.id,
    source.location_status,
    source.technical_status,
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM excel_equipment_import source
JOIN location_zones zone ON zone.name = source.location_name
ON CONFLICT DO NOTHING;

UPDATE excel_equipment_import source
SET equipment_id = equipment.id
FROM equipment
WHERE equipment.equipment_code = source.equipment_code;

UPDATE excel_equipment_import source
SET differences = NULLIF(concat_ws(
    '; ',
    CASE WHEN equipment.name IS DISTINCT FROM source.source_name THEN 'nombre operativo distinto' END,
    CASE WHEN equipment.category IS DISTINCT FROM source.equipment_category THEN 'categoría operativa distinta' END,
    CASE WHEN equipment.daily_price IS DISTINCT FROM source.daily_price THEN 'precio operativo distinto' END,
    CASE WHEN source.price_currency = 'USD' THEN 'precio fuente en USD; la interfaz actual lo muestra con formato ARS' END,
    CASE WHEN equipment.location_status IS DISTINCT FROM source.location_status THEN 'ubicación/estado operativo distinto' END,
    CASE WHEN equipment.technical_status IS DISTINCT FROM source.technical_status THEN 'estado técnico operativo distinto' END,
    CASE WHEN zone.name IS DISTINCT FROM source.location_name THEN 'zona operativa distinta' END
), '')
FROM equipment
JOIN location_zones zone ON zone.id = equipment.location_zone_id
WHERE equipment.id = source.equipment_id;

DO $$
BEGIN
    IF (SELECT COUNT(*) FROM excel_equipment_import WHERE equipment_id IS NOT NULL) <> 12 THEN
        RAISE EXCEPTION 'No se pudieron vincular las 12 filas de Equipamiento_Inventario a equipos operativos.';
    END IF;
END
$$;

SELECT setval(
    'equipment_code_seq',
    GREATEST(
        (SELECT last_value FROM equipment_code_seq),
        COALESCE((
            SELECT MAX((regexp_replace(equipment_code, '\D', '', 'g'))::bigint)
            FROM equipment
            WHERE equipment_code ~ '^EQ-[0-9]+$'
        ), 0)
    ),
    TRUE
);

CREATE TABLE excel_client_import (
    source_row SMALLINT PRIMARY KEY,
    source_client_id VARCHAR(32) NOT NULL,
    display_name VARCHAR(200) NOT NULL,
    contact_name VARCHAR(200) NOT NULL,
    phone VARCHAR(50) NOT NULL,
    delivery_address VARCHAR(300) NOT NULL,
    zone VARCHAR(120) NOT NULL,
    guarantee VARCHAR(200) NOT NULL,
    client_id UUID REFERENCES clients(id)
);

INSERT INTO excel_client_import (
    source_row, source_client_id, display_name, contact_name, phone,
    delivery_address, zone, guarantee
)
VALUES
    (2, 'PROD-01', 'Underground Visuals S.A.', 'Martín Soler', '11-4567-8900', 'Av. Libertador 4500', 'CABA / Palermo', 'Pagaré firmado'),
    (3, '002', 'Esteban Producciones', 'Esteban Quito', '+5491145678900', 'Libertador 4500 piso 3', 'Capital Federal', 'DNI original'),
    (4, 'PROD-03', 'Luz de Luna Films', 'Florencia Peña', '011 4799-1234', 'Calle 14 N° 850', 'San Isidro', 'Seguro de caución'),
    (5, '4', 'Nico Perez (Freelance)', 'Nico', '15-3344-5566', 'Retira por depósito', 'Zona Norte', 'Efectivo $50.000'),
    (6, 'PROD-005', 'Indie Cinema BA', 'Lucía Velez', '1166778899', 'Fitz Roy 1800', 'Palermo Hollywood', 'Cheque en garantía'),
    (7, '06', 'Festivales del Norte', 'Santi', '+54 9 11 2233 4455', 'Panamericana Km 45', 'Pilar', 'Pagaré'),
    (8, '7', 'Tercer Ojo Contenidos', 'Gabriel Sosa', '0230-4455667', 'Av. Maipú 2200', 'Vicente López', 'Tarjeta de crédito'),
    (9, 'PROD-08', 'Mariano Castro', 'Mariano', 'Sin cel (solo mail)', 'Cabello 3400', 'Recoleta', 'Confianza de palabra'),
    (10, 'PROD-09', 'Rock BA Productora', 'Tato', '11-8899-0011', 'Av. Corrientes 6200', 'Chacarita', 'Pagaré en USD'),
    (11, '10', 'Canal 4 Local', 'Ing. Bermudez', '+543874119988', 'Salta Capital', 'Interior', 'Convenio anual');

INSERT INTO clients (
    id, display_name, email, phone, document_number, risk, notes, created_at, updated_at
)
SELECT
    CASE source_row
        WHEN 2 THEN '00000000-0000-0000-0000-000000000601'::uuid
        WHEN 3 THEN '00000000-0000-0000-0000-000000000602'::uuid
        WHEN 4 THEN '00000000-0000-0000-0000-000000000603'::uuid
        WHEN 5 THEN '00000000-0000-0000-0000-000000000604'::uuid
        WHEN 6 THEN '00000000-0000-0000-0000-000000000605'::uuid
        WHEN 7 THEN '00000000-0000-0000-0000-000000000606'::uuid
        WHEN 8 THEN '00000000-0000-0000-0000-000000000607'::uuid
        WHEN 9 THEN '00000000-0000-0000-0000-000000000608'::uuid
        WHEN 10 THEN '00000000-0000-0000-0000-000000000609'::uuid
        WHEN 11 THEN '00000000-0000-0000-0000-000000000610'::uuid
    END,
    source.display_name,
    'excel-client-' || lpad((source_row - 1)::text, 3, '0') || '@migration.invalid',
    source.phone,
    'EXCEL-CLIENT-' || lpad((source_row - 1)::text, 3, '0'),
    'VERDE',
    concat_ws(
        ' | ',
        'Importado desde Excel; ID fuente: ' || source.source_client_id,
        'Contacto: ' || source.contact_name,
        'Dirección: ' || source.delivery_address,
        'Zona: ' || source.zone,
        'Garantía: ' || source.guarantee
    ),
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM excel_client_import source
ON CONFLICT DO NOTHING;

UPDATE excel_client_import source
SET client_id = clients.id
FROM clients
WHERE clients.document_number = 'EXCEL-CLIENT-' || lpad((source.source_row - 1)::text, 3, '0');

DO $$
BEGIN
    IF (SELECT COUNT(*) FROM excel_client_import WHERE client_id IS NOT NULL) <> 10 THEN
        RAISE EXCEPTION 'No se pudieron vincular las 10 filas de Productoras_Clientes a clientes operativos.';
    END IF;
END
$$;

CREATE TABLE excel_rental_import (
    source_row SMALLINT PRIMARY KEY,
    contract_number VARCHAR(32) NOT NULL,
    source_client_row SMALLINT NOT NULL REFERENCES excel_client_import(source_row),
    client_id UUID REFERENCES clients(id),
    source_equipment_text VARCHAR(500) NOT NULL,
    pickup_date_text VARCHAR(80) NOT NULL,
    planned_return_date_text VARCHAR(80) NOT NULL,
    actual_return_date_text VARCHAR(80),
    total_amount_text VARCHAR(40) NOT NULL,
    total_amount NUMERIC(12,2) NOT NULL,
    payment_status VARCHAR(200) NOT NULL,
    return_observations VARCHAR(500) NOT NULL
);

INSERT INTO excel_rental_import (
    source_row, contract_number, source_client_row, source_equipment_text,
    pickup_date_text, planned_return_date_text, actual_return_date_text,
    total_amount_text, total_amount, payment_status, return_observations
)
VALUES
    (2, 'ALQ-1001', 2, '1x Sony Alpha A7 III, 1x Lente 24-70mm', '10/05/2026', '12/05/2026', '12/05/2026', '$120.000', 120000.00, 'Pagado total transferencia', 'Todo ok'),
    (3, '1002', 3, '1x SONY A7 III (Cuerpo)', '2026-05-11', '2026-05-13', NULL, '70000', 70000.00, 'Seña 50% debe saldo', 'Todavía no devolvieron (reclamar)'),
    (4, 'ALQ-1003', 4, '2x Panel LED Godox, 1x Trípode', '12 de Mayo 2026', '15 de Mayo 2026', '16 de Mayo 2026', '$ 42.000,00', 42000.00, 'Efectivo contra entrega', 'Entregó 1 día tarde, cobrar recargo'),
    (5, '1004', 5, '1x Micrófono Shure SM58', '14/05/26', '15/05/26', NULL, '8500', 8500.00, 'Anotado fiado', 'Sigue en rodaje (pidió prórroga de palabra)'),
    (6, 'ALQ-1005', 6, '1x Sony A7, 2x Bafle RCF 15', '2026-05-15', '2026-05-18', NULL, '$140.000', 140000.00, 'Pagó $80.000 resta flete', 'Se olvidaron de anotar si volvió'),
    (7, '1006', 7, 'Consola Behringer X32, 4x Tachos LED', '16/05/2026', '18/05/2026', '18/05/2026', '98000', 98000.00, 'Cheque a 30 días', 'Un tacho vino con ficha floja'),
    (8, 'ALQ-1007', 8, '1x Micrófono Corbatero Sennheiser', '18 de Mayo 2026', '20 de Mayo 2026', '20/05/2026', '$ 37.000', 37000.00, 'Transf pendiente', 'Micrófono impecable'),
    (9, '1008', 9, '1x Panel LED Godox', '20/05/2026', '22/05/2026', NULL, '15000', 15000.00, 'Seña $5000', 'En alquiler actual'),
    (10, 'ALQ-1009', 10, $rental$2x Bafle Activo RCF 15'', 1x Consola X32$rental$, '2026-05-21', '2026-05-24', NULL, '$ 185.000', 185000.00, 'Cta Cte productora', 'Retiraron hoy temprano'),
    (11, '1010', 11, 'Generador Honda 3000W', '22/05/2026', '25/05/2026', NULL, '165000', 165000.00, 'Abono 100% anticipado', 'En viaje a Salta');

UPDATE excel_rental_import rental_source
SET client_id = client_import.client_id
FROM excel_client_import client_import
WHERE client_import.source_row = rental_source.source_client_row;

CREATE TABLE excel_rental_item_import (
    source_rental_row SMALLINT NOT NULL REFERENCES excel_rental_import(source_row),
    item_number SMALLINT NOT NULL,
    source_description VARCHAR(200) NOT NULL,
    requested_quantity SMALLINT NOT NULL CHECK (requested_quantity > 0),
    PRIMARY KEY (source_rental_row, item_number)
);

INSERT INTO excel_rental_item_import (
    source_rental_row, item_number, source_description, requested_quantity
)
VALUES
    (2, 1, 'Sony Alpha A7 III', 1),
    (2, 2, 'Lente 24-70mm', 1),
    (3, 1, 'SONY A7 III (Cuerpo)', 1),
    (4, 1, 'Panel LED Godox', 2),
    (4, 2, 'Trípode', 1),
    (5, 1, 'Micrófono Shure SM58', 1),
    (6, 1, 'Sony A7', 1),
    (6, 2, 'Bafle RCF 15', 2),
    (7, 1, 'Consola Behringer X32', 1),
    (7, 2, 'Tachos LED', 4),
    (8, 1, 'Micrófono Corbatero Sennheiser', 1),
    (9, 1, 'Panel LED Godox', 1),
    (10, 1, 'Bafle Activo RCF 15', 2),
    (10, 2, 'Consola X32', 1),
    (11, 1, 'Generador Honda 3000W', 1);

CREATE TABLE excel_rental_item_equipment_link (
    source_rental_row SMALLINT NOT NULL,
    item_number SMALLINT NOT NULL,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    PRIMARY KEY (source_rental_row, item_number, equipment_id),
    FOREIGN KEY (source_rental_row, item_number)
        REFERENCES excel_rental_item_import(source_rental_row, item_number)
);

INSERT INTO excel_rental_item_equipment_link (
    source_rental_row, item_number, equipment_id
)
SELECT mapping.source_rental_row, mapping.item_number, equipment.id
FROM (
    VALUES
        (2, 1, 'EQ-001'),
        (2, 2, 'EQ-002'),
        (3, 1, 'EQ-011'),
        (4, 1, 'EQ-009'),
        (4, 2, 'EQ-007'),
        (5, 1, 'EQ-004'),
        (6, 1, 'EQ-001'),
        (6, 2, 'EQ-005'),
        (6, 2, 'EQ-012'),
        (7, 1, 'EQ-003'),
        (7, 2, 'EQ-006'),
        (8, 1, 'EQ-008'),
        (9, 1, 'EQ-009'),
        (10, 1, 'EQ-005'),
        (10, 1, 'EQ-012'),
        (10, 2, 'EQ-003'),
        (11, 1, 'EQ-010')
) AS mapping(source_rental_row, item_number, equipment_code)
JOIN equipment ON equipment.equipment_code = mapping.equipment_code
ON CONFLICT DO NOTHING;

DO $$
BEGIN
    IF (SELECT COUNT(*) FROM excel_rental_import WHERE client_id IS NOT NULL) <> 10 THEN
        RAISE EXCEPTION 'No se pudieron vincular los 10 contratos a clientes.';
    END IF;
    IF (SELECT COUNT(*) FROM excel_rental_item_import) <> 15 THEN
        RAISE EXCEPTION 'La hoja Registro_Alquileres debe conservar sus 15 líneas de equipos.';
    END IF;
    IF (SELECT COUNT(*) FROM excel_rental_item_equipment_link) <> 17 THEN
        RAISE EXCEPTION 'No se pudieron enlazar todas las unidades existentes del registro de alquileres.';
    END IF;
END
$$;

CREATE VIEW excel_rental_item_reconciliation AS
SELECT
    rental.contract_number,
    item.source_rental_row,
    item.item_number,
    item.source_description,
    item.requested_quantity,
    COUNT(link.equipment_id)::SMALLINT AS linked_units,
    GREATEST(item.requested_quantity - COUNT(link.equipment_id), 0)::SMALLINT AS unlinked_quantity
FROM excel_rental_item_import item
JOIN excel_rental_import rental ON rental.source_row = item.source_rental_row
LEFT JOIN excel_rental_item_equipment_link link
    ON link.source_rental_row = item.source_rental_row
   AND link.item_number = item.item_number
GROUP BY
    rental.contract_number,
    item.source_rental_row,
    item.item_number,
    item.source_description,
    item.requested_quantity;
