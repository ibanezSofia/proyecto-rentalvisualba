# Data Model: Pre-reservas persistentes

## PreReservation (`pre_reservations`)

| Field | Type | Constraints |
|---|---|---|
| `id` | UUID | Primary key |
| `client_id` | UUID | Required FK to `clients.id` |
| `status` | VARCHAR(20) | Required; `PENDIENTE`, `AUTORIZADA` or `RECHAZADA` |
| `start_date` | DATE | Required |
| `end_date` | DATE | Required; not earlier than `start_date` |
| `total_amount` | NUMERIC(12,2) | Required, non-negative |
| `created_at` | TIMESTAMPTZ | Required |
| `updated_at` | TIMESTAMPTZ | Required |

Una pre-reserva pertenece a un cliente y contiene uno o más ítems.

## PreReservationItem (`pre_reservation_items`)

| Field | Type | Constraints |
|---|---|---|
| `id` | UUID | Primary key |
| `pre_reservation_id` | UUID | Required FK to `pre_reservations.id`, cascade delete |
| `equipment_id` | UUID | Required FK to `equipment.id` |
| `daily_price` | NUMERIC(12,2) | Required, non-negative snapshot |
| `created_at` | TIMESTAMPTZ | Required |
| `updated_at` | TIMESTAMPTZ | Required |

Restricción única: `(pre_reservation_id, equipment_id)`.

## Reglas de disponibilidad

- Un equipo está disponible si su `location_status` es `IN_DEPOT`, su `technical_status` es `OPTIMAL` y no existe solapamiento con:
  - un alquiler `ACTIVE` cuyas fechas se cruzan con la pre-reserva;
  - otra pre-reserva no `RECHAZADA` cuyas fechas se cruzan, excluyendo la propia pre-reserva.
- El solapamiento es inclusivo: `start_date <= otra.end_date` y `otra.start_date <= end_date`.
- El backend devuelve `OK` o `CONFLICTO`; el estado de la pre-reserva es independiente.
- Autorizar una pre-reserva con `CONFLICTO` se rechaza con `409`.

## Alineación de nombres

| Nombre funcional del plan | Tabla real | Nota |
|---|---|---|
| `alquileres` | `rentals` | Cabecera de alquiler |
| `lineas_detalle` | `rental_items` | Detalle de equipos del alquiler |
| `devoluciones` | `return_operations` | Registro de check-in |
| `pre_reservas` | `pre_reservations` | Nueva cabecera de pre-reserva |
| `pre_reserva_detalle` | `pre_reservation_items` | Nuevo detalle de equipos |

No se renombran tablas existentes ni se modifican migraciones aplicadas.
