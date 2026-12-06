-- Un ítem ya devuelto (check-in) deja de contar como alquilado aunque el alquiler siga activo por otros ítems.
CREATE OR REPLACE VIEW inventory_items AS
WITH equipment_availability AS (
    SELECT
        e.*,
        EXISTS (
            SELECT 1
            FROM rental_items ri
            JOIN rentals r ON r.id = ri.rental_id
            WHERE ri.equipment_id = e.id
              AND r.status IN ('ACTIVE', 'EN_MORA')
              AND NOT EXISTS (SELECT 1 FROM return_operations ro WHERE ro.rental_item_id = ri.id)
        ) AS has_active_rental
    FROM equipment e
),
kit_availability AS (
    SELECT
        k.id,
        EXISTS (
            SELECT 1 FROM kit_components kc WHERE kc.kit_id = k.id
        ) AS has_components,
        EXISTS (
            SELECT 1
            FROM kit_components kc
            JOIN equipment ce ON ce.id = kc.equipment_id
            WHERE kc.kit_id = k.id
              AND (ce.location_status <> 'IN_DEPOT' OR ce.technical_status <> 'OPTIMAL')
        ) AS has_unavailable_component,
        EXISTS (
            SELECT 1
            FROM kit_components kc
            JOIN equipment ce ON ce.id = kc.equipment_id
            WHERE kc.kit_id = k.id
              AND (
                  ce.location_status = 'RENTED'
                  OR EXISTS (
                      SELECT 1
                      FROM rental_items ri
                      JOIN rentals r ON r.id = ri.rental_id
                      WHERE ri.equipment_id = ce.id
                        AND r.status IN ('ACTIVE', 'EN_MORA')
                        AND NOT EXISTS (SELECT 1 FROM return_operations ro WHERE ro.rental_item_id = ri.id)
                  )
              )
        ) AS has_rented_component
    FROM kits k
)
SELECT
    'EQUIPMENT-' || e.id::text AS item_key,
    'EQUIPMENT'::varchar AS item_type,
    e.id AS id,
    e.equipment_code AS code,
    e.name AS name,
    e.category AS category,
    e.daily_price AS daily_price,
    e.location_zone_id AS location_zone_id,
    z.name AS location_zone_name,
    e.location_status AS location_status,
    e.technical_status AS technical_status,
    (e.location_status = 'IN_DEPOT' AND e.technical_status = 'OPTIMAL'
        AND NOT e.has_active_rental) AS available,
    (e.location_status <> 'RENTED' AND NOT e.has_active_rental) AS editable,
    CASE
        WHEN e.location_status = 'RENTED' OR e.has_active_rental THEN 'RENTED'
        WHEN e.location_status = 'IN_DEPOT' AND e.technical_status = 'OPTIMAL'
            AND NOT e.has_active_rental THEN 'AVAILABLE'
        ELSE 'NEEDS_ATTENTION'
    END AS combined_state,
    CASE
        WHEN e.location_status = 'RENTED' OR e.has_active_rental THEN 'Equipo alquilado'
        WHEN e.location_status <> 'IN_DEPOT' THEN 'Equipo fuera de depósito'
        WHEN e.technical_status <> 'OPTIMAL' THEN 'Equipo no está en estado técnico óptimo'
        ELSE NULL
    END AS unavailable_reason,
    e.created_at AS created_at,
    e.updated_at AS updated_at
FROM equipment_availability e
JOIN location_zones z ON z.id = e.location_zone_id

UNION ALL

SELECT
    'KIT-' || k.id::text AS item_key,
    'KIT'::varchar AS item_type,
    k.id AS id,
    k.kit_code AS code,
    k.name AS name,
    'Kit'::varchar AS category,
    k.daily_price AS daily_price,
    NULL::uuid AS location_zone_id,
    NULL::varchar AS location_zone_name,
    NULL::varchar AS location_status,
    NULL::varchar AS technical_status,
    (ka.has_components AND NOT ka.has_unavailable_component
        AND NOT ka.has_rented_component) AS available,
    (NOT ka.has_rented_component) AS editable,
    CASE
        WHEN ka.has_rented_component THEN 'RENTED'
        WHEN ka.has_components AND NOT ka.has_unavailable_component THEN 'AVAILABLE'
        ELSE 'NEEDS_ATTENTION'
    END AS combined_state,
    CASE
        WHEN NOT ka.has_components THEN 'Kit sin componentes'
        WHEN ka.has_rented_component THEN 'Algún componente está alquilado'
        WHEN ka.has_unavailable_component THEN 'Algún componente no está disponible'
        ELSE NULL
    END AS unavailable_reason,
    k.created_at AS created_at,
    k.updated_at AS updated_at
FROM kits k
JOIN kit_availability ka ON ka.id = k.id;
