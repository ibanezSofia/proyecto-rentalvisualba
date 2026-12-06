# Research: Pre-reservas persistentes

## Decision: Modelo cabecera + ítems

**Decision**: Usar `pre_reservations` para la solicitud y `pre_reservation_items` para los equipos.

**Rationale**: Una pre-reserva puede incluir varios equipos y el proyecto ya usa el patrón `rentals` + `rental_items`. La tabla de ítems permite FKs reales a `equipment`, precio diario histórico y restricción de unicidad por equipo.

**Alternatives considered**: Guardar un `equipment_id` único en la cabecera (insuficiente para el formulario actual); guardar un array de IDs (pierde integridad referencial y precio por equipo).

## Decision: Cliente existente seleccionado por ID

**Decision**: El panel selecciona un cliente existente y la API recibe `clientId`.

**Rationale**: `clients` exige email, teléfono y documento únicos. Crear clientes automáticamente desde el formulario de pre-reserva generaría registros incompletos o duplicados. El alcance no incluye un ABM de clientes.

**Alternatives considered**: Resolver/crear cliente por email en el backend (datos incompletos); permitir `client_id` nullable (rompe la FK requerida).

## Decision: Disponibilidad calculada en backend

**Decision**: Calcular `OK`/`CONFLICTO` al consultar y al decidir, usando alquileres `ACTIVE`, pre-reservas no rechazadas, estado `IN_DEPOT` + `OPTIMAL` y solapamiento inclusivo de fechas.

**Rationale**: La constitución exige una única fuente de verdad y rechazar dobles reservas. El frontend conserva el cálculo como vista previa, pero la decisión final es del backend.

**Alternatives considered**: Confiar en el flag enviado por el frontend (manipulable); persistir el flag (se desactualiza).

## Decision: Kits expandidos a equipos

**Decision**: Al guardar, el frontend expande un kit a sus equipos componentes y el backend persiste solo equipos.

**Rationale**: La FK requerida es hacia `equipment`; los componentes ya tienen ID y disponibilidad propia, tal como exige la constitución. El total confirmado por el mostrador se conserva.

**Alternatives considered**: Agregar una FK a `kits` (fuera del alcance solicitado); persistir nombres libres (sin integridad).

## Decision: No modificar el historial Flyway

**Decision**: Agregar `V10__pre_reservations.sql` y dejar V1–V9 intactas.

**Rationale**: Flyway valida checksums; editar migraciones aplicadas rompe instalaciones existentes. La migración nueva usa `IF NOT EXISTS` y `ON CONFLICT DO NOTHING` para la carga demo.

**Alternatives considered**: Renombrar tablas existentes para usar nombres del plan (rompe historial y código actual).

## Decision: Nombres reales del esquema

**Decision**: Documentar `alquileres` -> `rentals`, `lineas_detalle` -> `rental_items`, `devoluciones` -> `return_operations` y `pre_reservas` -> `pre_reservations`.

**Rationale**: El esquema real ya está en inglés y está referenciado por el código y las migraciones. La documentación elimina la ambigüedad sin una migración destructiva.

**Alternatives considered**: Renombrar tablas a español (mayor riesgo, sin beneficio funcional).
