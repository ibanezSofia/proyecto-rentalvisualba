ALTER TABLE excel_rental_import
    ADD COLUMN pickup_date DATE,
    ADD COLUMN planned_return_date DATE,
    ADD COLUMN actual_return_date DATE,
    ADD COLUMN operational_rental_id UUID REFERENCES rentals(id),
    ADD COLUMN import_status VARCHAR(32) NOT NULL DEFAULT 'STAGED_NOT_RETURNED'
        CHECK (import_status IN (
            'IMPORTED',
            'STAGED_NOT_RETURNED',
            'STAGED_INCOMPLETE',
            'READY_FOR_IMPORT'
        )),
    ADD COLUMN import_note TEXT;

CREATE UNIQUE INDEX uk_excel_rental_import_operational_rental
    ON excel_rental_import(operational_rental_id)
    WHERE operational_rental_id IS NOT NULL;

UPDATE excel_rental_import source
SET pickup_date = dates.pickup_date,
    planned_return_date = dates.planned_return_date,
    actual_return_date = dates.actual_return_date
FROM (
    VALUES
        (2, DATE '2026-05-10', DATE '2026-05-12', DATE '2026-05-12'),
        (3, DATE '2026-05-11', DATE '2026-05-13', NULL::date),
        (4, DATE '2026-05-12', DATE '2026-05-15', DATE '2026-05-16'),
        (5, DATE '2026-05-14', DATE '2026-05-15', NULL::date),
        (6, DATE '2026-05-15', DATE '2026-05-18', NULL::date),
        (7, DATE '2026-05-16', DATE '2026-05-18', DATE '2026-05-18'),
        (8, DATE '2026-05-18', DATE '2026-05-20', DATE '2026-05-20'),
        (9, DATE '2026-05-20', DATE '2026-05-22', NULL::date),
        (10, DATE '2026-05-21', DATE '2026-05-24', NULL::date),
        (11, DATE '2026-05-22', DATE '2026-05-25', NULL::date)
) AS dates(source_row, pickup_date, planned_return_date, actual_return_date)
WHERE source.source_row = dates.source_row;

UPDATE excel_rental_import source
SET import_status = CASE
        WHEN source.actual_return_date IS NULL THEN 'STAGED_NOT_RETURNED'
        WHEN EXISTS (
            SELECT 1
            FROM excel_rental_item_reconciliation reconciliation
            WHERE reconciliation.source_rental_row = source.source_row
              AND reconciliation.unlinked_quantity > 0
        ) THEN 'STAGED_INCOMPLETE'
        ELSE 'READY_FOR_IMPORT'
    END,
    import_note = CASE
        WHEN source.actual_return_date IS NULL
            THEN 'Sin fecha de devolución real en el Excel; requiere conciliación antes de cerrar/importar.'
        WHEN EXISTS (
            SELECT 1
            FROM excel_rental_item_reconciliation reconciliation
            WHERE reconciliation.source_rental_row = source.source_row
              AND reconciliation.unlinked_quantity > 0
        ) THEN 'La devolución figura en el Excel, pero faltan unidades físicas vinculadas.'
        ELSE 'Devolución real registrada y todas las unidades solicitadas están vinculadas.'
    END;

DO $$
BEGIN
    IF (SELECT COUNT(*) FROM excel_rental_import WHERE pickup_date IS NOT NULL) <> 10 THEN
        RAISE EXCEPTION 'No se pudieron normalizar las fechas de los 10 contratos fuente.';
    END IF;
    IF (SELECT COUNT(*) FROM excel_rental_import WHERE import_status = 'READY_FOR_IMPORT') <> 2 THEN
        RAISE EXCEPTION 'La conciliación de contratos cambió: se esperaban 2 contratos completos y devueltos.';
    END IF;
    IF (SELECT COUNT(*) FROM excel_rental_import WHERE import_status = 'STAGED_NOT_RETURNED') <> 6 THEN
        RAISE EXCEPTION 'La conciliación de devoluciones cambió: se esperaban 6 contratos sin fecha real de devolución.';
    END IF;
    IF (SELECT COUNT(*) FROM excel_rental_import WHERE import_status = 'STAGED_INCOMPLETE') <> 2 THEN
        RAISE EXCEPTION 'La conciliación de unidades cambió: se esperaban 2 contratos devueltos con unidades faltantes.';
    END IF;
    IF EXISTS (
        SELECT 1
        FROM rentals
        WHERE id IN (
            '00000000-0000-0000-0000-000000000701'::uuid,
            '00000000-0000-0000-0000-000000000702'::uuid
        )
    ) THEN
        RAISE EXCEPTION 'Los identificadores reservados para la importación ya existen en rentals.';
    END IF;
    IF EXISTS (
        SELECT 1
        FROM rental_items
        WHERE id IN (
            '00000000-0000-0000-0000-000000000711'::uuid,
            '00000000-0000-0000-0000-000000000712'::uuid,
            '00000000-0000-0000-0000-000000000713'::uuid
        )
    ) THEN
        RAISE EXCEPTION 'Los identificadores reservados para las líneas importadas ya existen.';
    END IF;
    IF NOT EXISTS (
        SELECT 1
        FROM excel_rental_import
        WHERE source_row = 2 AND contract_number = 'ALQ-1001'
    ) OR NOT EXISTS (
        SELECT 1
        FROM excel_rental_import
        WHERE source_row = 8 AND contract_number = 'ALQ-1007'
    ) THEN
        RAISE EXCEPTION 'Los contratos conciliados no coinciden con la fuente esperada.';
    END IF;
END
$$;

INSERT INTO rentals (
    id, client_id, status, start_date, end_date, total_amount, created_at, updated_at
)
SELECT
    CASE source.source_row
        WHEN 2 THEN '00000000-0000-0000-0000-000000000701'::uuid
        WHEN 8 THEN '00000000-0000-0000-0000-000000000702'::uuid
    END,
    source.client_id,
    'COMPLETED',
    source.pickup_date,
    source.planned_return_date,
    source.total_amount,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM excel_rental_import source
WHERE source.import_status = 'READY_FOR_IMPORT';

UPDATE excel_rental_import source
SET operational_rental_id = CASE source.source_row
        WHEN 2 THEN '00000000-0000-0000-0000-000000000701'::uuid
        WHEN 8 THEN '00000000-0000-0000-0000-000000000702'::uuid
    END,
    import_status = 'IMPORTED'
WHERE source.import_status = 'READY_FOR_IMPORT';

INSERT INTO rental_items (
    id, rental_id, equipment_id, daily_price, created_at, updated_at
)
SELECT
    mapping.rental_item_id,
    source.operational_rental_id,
    link.equipment_id,
    equipment_source.daily_price,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM (
    VALUES
        (2, 1, '00000000-0000-0000-0000-000000000711'::uuid),
        (2, 2, '00000000-0000-0000-0000-000000000712'::uuid),
        (8, 1, '00000000-0000-0000-0000-000000000713'::uuid)
) AS mapping(source_rental_row, item_number, rental_item_id)
JOIN excel_rental_import source
    ON source.source_row = mapping.source_rental_row
   AND source.import_status = 'IMPORTED'
JOIN excel_rental_item_equipment_link link
    ON link.source_rental_row = mapping.source_rental_row
   AND link.item_number = mapping.item_number
JOIN excel_equipment_import equipment_source
    ON equipment_source.equipment_id = link.equipment_id;

DO $$
BEGIN
    IF (SELECT COUNT(*) FROM rentals WHERE id IN (
        '00000000-0000-0000-0000-000000000701'::uuid,
        '00000000-0000-0000-0000-000000000702'::uuid
    )) <> 2 THEN
        RAISE EXCEPTION 'No se crearon los 2 alquileres históricos conciliados.';
    END IF;
    IF (SELECT COUNT(*) FROM rental_items WHERE id IN (
        '00000000-0000-0000-0000-000000000711'::uuid,
        '00000000-0000-0000-0000-000000000712'::uuid,
        '00000000-0000-0000-0000-000000000713'::uuid
    )) <> 3 THEN
        RAISE EXCEPTION 'No se crearon las 3 líneas de equipos conciliadas.';
    END IF;
    IF (SELECT COUNT(*) FROM excel_rental_import WHERE import_status = 'IMPORTED') <> 2 THEN
        RAISE EXCEPTION 'No se registraron los 2 contratos como importados.';
    END IF;
    IF EXISTS (
        SELECT 1
        FROM excel_rental_import
        WHERE (import_status = 'IMPORTED') <> (operational_rental_id IS NOT NULL)
    ) THEN
        RAISE EXCEPTION 'El estado de importación no coincide con el vínculo operativo.';
    END IF;
END
$$;
