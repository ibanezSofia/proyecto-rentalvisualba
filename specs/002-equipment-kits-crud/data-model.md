# Data Model: CRUD de Equipos y Kits

## Equipment

Representa una unidad física individual.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Clave interna inmutable |
| `equipmentCode` | String | Único, generado, formato `EQ-` + al menos tres dígitos; no se reutiliza |
| `name` | String | Obligatorio, no vacío |
| `category` | Categoría | Obligatoria; se consulta desde categorías existentes |
| `dailyPrice` | BigDecimal | Obligatorio, no negativo, `NUMERIC(12,2)`; se rechazan más de dos decimales; controles UI de paso 500 |
| `locationZone` | LocationZone | Obligatoria; FK, nunca texto libre |
| `locationStatus` | Enum | `IN_DEPOT`, `RENTED`, `IN_WORKSHOP`; `RENTED` no es asignable por CRUD |
| `technicalStatus` | Enum | `OPTIMAL`, `IN_REPAIR`, `UNDER_TECHNICAL_REVIEW` |
| `version` | Entero | Control de concurrencia optimista |
| `createdAt`, `updatedAt` | Instant | Auditoría temporal automática |

### Equipment rules

- Alta: `IN_DEPOT` + `OPTIMAL`.
- `RENTED` solo lo produce el dominio de alquiler.
- Si está `RENTED`, ninguna mutación de datos está permitida.
- Reservable/publicable solo con `IN_DEPOT` + `OPTIMAL` y sin reserva solapada.
- Crear y actualizar requieren permiso de inventario; eliminar requiere `ADMINISTRADOR`.
- Un equipo referenciado por `KitComponent` no puede eliminarse; `EquipmentService` debe consultar la relación y la respuesta debe identificar los kits afectados.

## Kit

Representa un conjunto comercial de equipos individuales.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Clave interna |
| `kitCode` | String | Único y estable; no incluye generación ni lectura QR en esta feature |
| `name` | String | Obligatorio, no vacío |
| `dailyPrice` | BigDecimal | Obligatorio, no negativo, `NUMERIC(12,2)`; la escritura manual no exige múltiplos de 500 y rechaza más de dos decimales |
| `components` | KitComponent[] | Al menos un componente; sin duplicados |
| `available` | Boolean derivado | Todos los componentes existen, `IN_DEPOT` y `OPTIMAL` |
| `version`, `createdAt`, `updatedAt` | Control/auditoría | Igual que Equipment |

`KitComponent` usa una tabla de relación con unicidad `(kit_id, equipment_id)`. El service rechaza auto-inclusión, repeticiones y componentes inexistentes.

## LocationZone

Zona física administrada del galpón.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Clave interna |
| `name` | String | Obligatorio, normalizado y único |
| `active` | Boolean | Desactivar conserva historia |
| `createdAt`, `updatedAt` | Instant | Auditoría temporal |

Solo `ADMINISTRADOR` puede crear zonas. Una zona referenciada no puede eliminarse/desactivarse sin informar los equipos afectados.

## AuditEvent

Registra actor, acción, recurso, recurso afectado, fecha/hora y datos relevantes del cambio. Se crea en la misma transacción que cada mutación de equipo, kit, zona o composición.

## Inventory result

Vista de lectura combinada paginada con `itemType` (`EQUIPMENT`/`KIT`), ID, código, nombre, categoría, precio, zona cuando corresponda, ambos estados, disponibilidad, `editable` y razones de indisponibilidad.

## State transitions

```text
Equipment:
  create -> IN_DEPOT + OPTIMAL
  rental service -> RENTED
  return/check-in -> IN_DEPOT + OPTIMAL
  technical review -> IN_WORKSHOP + UNDER_TECHNICAL_REVIEW
  repair -> IN_WORKSHOP + IN_REPAIR
  inventory CRUD: reject requested RENTED; reject all changes while RENTED
```
