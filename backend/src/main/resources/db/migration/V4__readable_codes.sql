-- Códigos legibles EQ-001 / KIT-001: se renumeran los existentes por orden de alta
-- y las secuencias pasan a generar los nuevos.
WITH numbered AS (
    SELECT id, ROW_NUMBER() OVER (ORDER BY created_at, id) AS n FROM equipment
)
UPDATE equipment e
SET equipment_code = 'EQ-' || LPAD(numbered.n::text, 3, '0')
FROM numbered
WHERE e.id = numbered.id;

WITH numbered AS (
    SELECT id, ROW_NUMBER() OVER (ORDER BY created_at, id) AS n FROM kits
)
UPDATE kits k
SET kit_code = 'KIT-' || LPAD(numbered.n::text, 3, '0')
FROM numbered
WHERE k.id = numbered.id;

SELECT setval('equipment_code_seq', GREATEST((SELECT COUNT(*) FROM equipment), 1), (SELECT COUNT(*) FROM equipment) > 0);
SELECT setval('kit_code_seq', GREATEST((SELECT COUNT(*) FROM kits), 1), (SELECT COUNT(*) FROM kits) > 0);
