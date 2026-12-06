---

description: "Task list for CRUD de Equipos y Kits"

---

# Tasks: CRUD de Equipos y Kits

**Input**: Design documents from `specs/002-equipment-kits-crud/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/inventory-api.md](./contracts/inventory-api.md), [quickstart.md](./quickstart.md)

**Tests**: No se agregan tareas de tests separadas porque la especificación no solicitó TDD; las tareas incluyen validación de contratos y los escenarios ejecutables de [quickstart.md](./quickstart.md).

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Preparar la estructura común y reemplazar vocabularios incompatibles antes de implementar los agregados.

- [X] T001 [P] Crear los paquetes de dominio `equipment`, `kit`, `location` e `inventory` con sus subpaquetes `controller`, `dto`, `entity`, `repository` y `service` bajo `backend/src/main/java/com/rentalvisualba/`
- [X] T002 [P] Crear los módulos tipados `frontend/lib/inventory-types.ts`, `frontend/lib/inventory-api.ts` y `frontend/components/admin/location-select.tsx`
- [X] T003 [P] Revisar `frontend/lib/data.ts` y `frontend/lib/status.ts` para sustituir los estados históricos por los valores oficiales `En Depósito`, `Alquilado`, `En Taller`, `Óptimo`, `En Reparación` y `En Revisión Técnica`, manteniendo los colores existentes
- [X] T004 Documentar en `backend/src/main/resources/application.yml` las propiedades necesarias para PostgreSQL y Flyway sin introducir `ddl-auto=update`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Crear persistencia, reglas transversales, errores y seguridad necesarios para todas las historias.

**CRITICAL**: Ninguna historia puede comenzar hasta completar esta fase.

- [X] T005 Crear la migración `backend/src/main/resources/db/migration/V3__inventory_equipment_kits.sql` con tablas normalizadas para `location_zones`, `equipment`, `kits` y `kit_components`, UUIDs, `TIMESTAMP WITH TIME ZONE`, FKs y unicidades requeridas
- [X] T006 Agregar en `V3__inventory_equipment_kits.sql` una secuencia segura para códigos públicos `EQ-` y `KIT-`, garantizando que `equipmentCode` y `kitCode` sean únicos, estables y no reutilizables
- [X] T007 Agregar en `V3__inventory_equipment_kits.sql` checks e índices para `location_status`, `technical_status`, categoría, zona, código y las FKs de `kit_components`; los códigos de estado persistidos deben ser `IN_DEPOT`, `RENTED`, `IN_WORKSHOP`, `OPTIMAL`, `IN_REPAIR` y `UNDER_TECHNICAL_REVIEW`
- [X] T008 Extender `backend/src/main/java/com/rentalvisualba/audit/entity/AuditEvent.java`, `backend/src/main/java/com/rentalvisualba/audit/repository/AuditEventRepository.java` y `backend/src/main/java/com/rentalvisualba/audit/service/AuditEventService.java` para registrar actor, acción, recurso, fecha/hora y metadatos de toda mutación de inventario dentro de la misma transacción
- [X] T009 Extender `backend/src/main/java/com/rentalvisualba/security/SessionAuthenticationFilter.java` y la configuración de seguridad para exponer el UUID del empleado autenticado al servicio de auditoría, conservando la autorización por roles
- [X] T010 Extender `backend/src/main/java/com/rentalvisualba/shared/error/GlobalExceptionHandler.java` con errores consistentes para validación, no encontrado, conflicto de equipo alquilado, zona en uso y versión optimista, incluyendo código estable y detalles de campos/IDs
- [X] T011 [P] Crear en `backend/src/main/java/com/rentalvisualba/inventory/` los enums compartidos y mapeadores de etiquetas exactas en español para ambos ejes, evitando que las entidades JPA expongan etiquetas de presentación
- [X] T012 Verificar la migración y compilación base desde `backend/` con `mvn test` antes de iniciar las historias

**Checkpoint**: Persistencia, actor de auditoría, estados, errores y seguridad transversal listos.

---

## Phase 3: User Story 1 - Gestionar equipos individuales y kits (Priority: P1) 🎯 MVP

**Goal**: Crear, consultar, actualizar y eliminar equipos y kits, conservando IDs estables y composición individual.

**Independent Test**: Crear un equipo y un kit, consultarlos, modificar campos permitidos, verificar componentes e intentar eliminar solo registros no alquilados ni comprometidos.

### Implementation

- [X] T013 [P] [US1] Crear `backend/src/main/java/com/rentalvisualba/equipment/entity/Equipment.java` con UUID, `equipmentCode` inmutable, nombre obligatorio/no vacío, categoría obligatoria, `BigDecimal dailyPrice` no negativo, zona FK, `@Version`, estados independientes y `createdAt`/`updatedAt`
- [X] T014 [P] [US1] Crear `backend/src/main/java/com/rentalvisualba/kit/entity/Kit.java` y `KitComponent.java` con código estable, nombre obligatorio/no vacío, precio no negativo y relación de componentes con unicidad `(kit_id, equipment_id)`
- [X] T015 [P] [US1] Crear `backend/src/main/java/com/rentalvisualba/location/entity/LocationZone.java` con nombre obligatorio normalizado/único, flag activo y timestamps; impedir la eliminación de zonas referenciadas
- [X] T016 [P] [US1] Crear repositorios JPA en `backend/src/main/java/com/rentalvisualba/{equipment,kit,location}/repository/` para búsquedas por UUID/código, referencias de zona, componentes, conflictos de alquiler y kits afectados por un equipo
- [X] T017 [P] [US1] Crear DTOs validados de request/response en `backend/src/main/java/com/rentalvisualba/{equipment,kit,location}/dto/`, excluyendo IDs, códigos generados, estados de alquiler y timestamps de los payloads de alta
- [X] T018 [US1] Implementar `EquipmentService.java` en `backend/src/main/java/com/rentalvisualba/equipment/service/` con alta por defecto `IN_DEPOT` + `OPTIMAL`, código generado, allowlist de campos editables, bloqueo si está `RENTED`, control `@Version`, auditoría, creación/actualización para permisos de inventario y eliminación exclusiva de `ADMINISTRADOR`; antes de eliminar, consultar los kits afectados y devolver un conflicto `409` descriptivo
- [X] T019 [US1] Implementar `KitService.java` en `backend/src/main/java/com/rentalvisualba/kit/service/` validando al menos un componente, existencia, no repetición, no auto-inclusión y disponibilidad de los componentes incorporados (`IN_DEPOT`, `OPTIMAL`, sin alquiler activo); bloquear actualización/eliminación de kits con componentes alquilados o comprometidos y derivar disponibilidad solo cuando todos los componentes estén disponibles. Cobertura en `backend/src/test/java/com/rentalvisualba/kit/KitDatabaseIntegrationTest.java`
- [X] T020 [US1] Implementar `LocationZoneService.java` en `backend/src/main/java/com/rentalvisualba/location/service/` para normalizar nombres, rechazar duplicados, proteger zonas en uso y registrar auditoría
- [X] T021 [US1] Crear `EquipmentController.java`, `KitController.java` y `LocationZoneController.java` bajo `backend/src/main/java/com/rentalvisualba/{equipment,kit,location}/controller/` con los endpoints CRUD del contrato, respuestas DTO, creación/actualización para permisos de inventario y eliminación limitada a `ADMINISTRADOR`
- [X] T022 [US1] Aplicar `@PreAuthorize` en los controllers y services de `backend/src/main/java/com/rentalvisualba/{equipment,kit,location}/` para permitir zonas solo a `ADMINISTRADOR` y preservar permisos existentes de inventario
- [X] T023 [US1] Implementar `frontend/lib/inventory-api.ts` con funciones tipadas para CRUD de equipos, kits y zonas usando `apiRequest`, propagando conflictos y errores de validación
- [X] T024 [US1] Crear `frontend/components/admin/inventory/add-device-form.tsx` y `frontend/components/admin/inventory/add-kit-form.tsx` con validación de campos, selector obligatorio de zona, selección de componentes y confirmación previa a eliminación
- [X] T025 [US1] Integrar altas, ediciones, consultas y eliminaciones en `frontend/app/admin/(mostrador)/inventario/page.tsx` y `frontend/components/admin/inventario-tabla.tsx`, reemplazando mutaciones exclusivamente locales por respuestas API

**Checkpoint**: El CRUD de equipos, kits y zonas funciona de forma independiente con persistencia, DTOs y auditoría.

---

## Phase 4: User Story 2 - Controlar estados y ubicaciones físicas (Priority: P1)

**Goal**: Aplicar los dos ejes sin ambigüedad, seleccionar zonas sin texto libre y bloquear cualquier edición de alquilados.

**Independent Test**: Editar un equipo no alquilado en cada eje y zona, intentar asignar `RENTED` y repetir todas las mutaciones sobre un equipo alquilado.

### Implementation

- [X] T026 [P] [US2] Completar `frontend/components/admin/location-select.tsx` para mostrar únicamente zonas recibidas por API, ocultar texto libre y mostrar `Agregar Ubicacion` solo para `ADMINISTRADOR`
- [X] T027 [P] [US2] Actualizar `frontend/lib/inventory-status.ts` para mapear cada valor oficial a su color existente y exponer etiquetas exactas sin `Operativo`, `Baja`, `Sin revisar` ni estados adicionales
- [X] T028 [US2] Extender `frontend/lib/inventory-types.ts` con tipos discriminados para `locationStatus`, `technicalStatus`, zona y `editable`, evitando `any`
- [X] T029 [US2] Actualizar `frontend/components/admin/inventario-tabla.tsx` y `frontend/components/admin/inventory/item-cells.tsx` para separar visualmente estado de ubicación y estado técnico, excluir `Alquilado` de las opciones manuales y deshabilitar todos los controles cuando `editable=false`
- [X] T030 [US2] Implementar en `backend/src/main/java/com/rentalvisualba/equipment/service/EquipmentService.java` las transiciones permitidas del CRUD, rechazando solicitudes con `RENTED`, preservando la regla de alquiler como único escritor de ese estado y auditando cada cambio de estado/zona
- [X] T031 [US2] Implementar en `backend/src/main/java/com/rentalvisualba/equipment/controller/EquipmentController.java` y `backend/src/main/java/com/rentalvisualba/shared/error/GlobalExceptionHandler.java` respuestas `409` con código estable para equipos alquilados, conflictos de versión y zonas inválidas
- [X] T032 [US2] Integrar el diálogo de alta de zonas de `frontend/components/admin/inventory/add-zone-dialog.tsx` con `backend/src/main/java/com/rentalvisualba/location/controller/LocationZoneController.java`, refrescando opciones después de crear y mostrando error explícito si el rol no es administrador

**Checkpoint**: Los ejes oficiales, colores, zonas predefinidas y bloqueos se cumplen en UI y API.

---

## Phase 5: User Story 3 - Encontrar y revisar inventario (Priority: P1)

**Goal**: Consultar equipos y kits mediante búsqueda y filtros combinables, con disponibilidad derivada y paginación.

**Independent Test**: Aplicar cada filtro aislado y combinado sobre datos variados y verificar que cada resultado satisface todos los criterios activos.

### Implementation

- [X] T033 [P] [US3] Crear `backend/src/main/java/com/rentalvisualba/inventory/dto/InventoryQuery.java` y `InventoryResponse.java` con paginación, tipo, nombre/código, categoría, zona, ambos estados, `available` y estado combinado
- [X] T034 [P] [US3] Implementar `InventoryRepository.java` bajo `backend/src/main/java/com/rentalvisualba/inventory/repository/` con SQL nativo para aplicar todos los filtros server-side, búsqueda normalizada, unión de equipos/kits y paginación sobre los índices existentes
- [X] T035 [US3] Implementar `InventoryService.java` en `backend/src/main/java/com/rentalvisualba/inventory/service/` para combinar equipos/kits, derivar disponibilidad y razones como componente alquilado, y marcar `editable`
- [X] T036 [US3] Crear `InventoryController.java` en `backend/src/main/java/com/rentalvisualba/inventory/controller/` con `GET /api/v1/inventory`, paginación y parámetros del contrato
- [X] T037 [US3] Integrar `frontend/lib/inventory-api.ts` con `GET /api/v1/inventory`, serializando filtros activos y paginación sin filtrar la fuente de verdad en memoria
- [X] T038 [US3] Extender `frontend/components/admin/inventario-tabla.tsx` con búsqueda por nombre/código, categoría, stock/ubicación, estado técnico, zona, estado combinado, disponibilidad, paginación y estado vacío explícito
- [X] T039 [US3] Actualizar `frontend/app/admin/(mostrador)/inventario/page.tsx` y `frontend/hooks/use-inventory.ts` para gestionar carga, error, limpieza de filtros y refresco de resultados tras mutaciones

**Checkpoint**: El inventario combinado permite encontrar equipos y kits persistidos sin depender de datos estáticos.

---

## Phase 6: User Story 4 - Identificar y valorar equipos (Priority: P2)

**Goal**: Mostrar códigos estables y editar el precio diario con pasos exactos de 500.

**Independent Test**: Dar de alta un equipo, verificar su código estable y cambiar el precio con incrementos/decrementos de 500, incluyendo el bloqueo de alquilados.

### Implementation

- [X] T040 [US4] Completar la generación y exposición de `equipmentCode` `EQ-` + al menos tres dígitos en `EquipmentService.java`, sin aceptar edición ni reutilización
- [X] T041 [US4] Extender `backend/src/main/java/com/rentalvisualba/equipment/dto/EquipmentRequests.java` y `backend/src/main/java/com/rentalvisualba/equipment/service/EquipmentService.java` para validar `BigDecimal` no negativo, `NUMERIC(12,2)` con máximo dos decimales, control de versión y rechazo si el equipo está `RENTED`
- [X] T042 [US4] Actualizar `frontend/components/admin/inventory/item-cells.tsx` y `frontend/components/admin/inventory/price-input.tsx` con campo de precio numérico, controles +/- de `500`, aceptación manual de cualquier importe válido no negativo con máximo dos decimales, confirmación de valor inválido y bloqueo de precio en alquilados
- [X] T043 [US4] Mostrar `equipmentCode` y `kitCode` en las vistas de inventario y detalle mediante `frontend/lib/inventory-types.ts`, sin generar etiquetas, impresión ni cámara/escaneo QR

**Checkpoint**: La identificación y el precio cumplen el contrato y no permiten eludir el bloqueo por alquiler.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Verificar integración completa, rendimiento, documentación y consistencia de la entrega.

- [X] T044 [P] Actualizar [quickstart.md](./quickstart.md) con los endpoints, comandos y nombres finales de archivos del backend/frontend
- [X] T045 [P] Revisar `backend/src/main/java/com/rentalvisualba/` para confirmar que ningún controller devuelve entidades JPA ni acepta códigos, estados de alquiler o timestamps asignables
- [X] T046 [P] Revisar `frontend/` para eliminar referencias funcionales a `EN_SERVICIO_TECNICO`, `BAJA`, `OPERATIVO_CON_OBSERVACIONES` y `SIN_REVISAR` en la superficie de inventario
- [X] T047 Ejecutar `cd backend; mvn test` y `cd frontend; pnpm build`, resolver errores de compilación y documentar resultados en la entrega
- [ ] T048 Ejecutar manualmente todos los escenarios de [quickstart.md](./quickstart.md), incluyendo permisos de creación/actualización y eliminación, precio manual no múltiplo de 500 con hasta dos decimales, rechazo de más de dos decimales, conflictos `409` por equipos incluidos en kits, kits incompletos, filtros combinados, auditoría y objetivos de rendimiento. La cobertura API/automatizada está completa; queda pendiente la interacción manual de UI y la medición de rendimiento.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 Setup**: Sin dependencias; T001-T004 pueden comenzar en paralelo.
- **Phase 2 Foundational**: Depende de Phase 1 y bloquea todas las historias; T005-T011 pueden dividirse por archivos, T012 requiere sus resultados.
- **Phase 3 US1**: Depende de Phase 2; entrega el MVP de CRUD.
- **Phase 4 US2**: Depende de US1 para reutilizar CRUD y DTOs, aunque sus reglas de bloqueo se validan de forma independiente.
- **Phase 5 US3**: Depende de las entidades y contratos de US1/US2 para consultar estados y zonas.
- **Phase 6 US4**: Depende de los DTOs y controles editables de US1/US2.
- **Phase 7 Polish**: Depende de todas las historias seleccionadas.

### User Story Dependencies

- **US1 (P1)**: Después de Phase 2; MVP recomendado.
- **US2 (P1)**: Después de US1; integra estados, permisos y zonas con el CRUD.
- **US3 (P1)**: Después de US1 y US2; consume el modelo completo de inventario.
- **US4 (P2)**: Después de US1 y US2; puede trabajarse en paralelo con US3 una vez definidos los DTOs.

### Parallel Opportunities

- Phase 1: T001/T002/T003/T004 en paralelo.
- Phase 2: T008/T009/T010/T011 en paralelo después de acordar la migración T005; T006 y T007 son secuenciales porque modifican el mismo archivo de migración.
- US1: T013/T014/T015/T016/T017 en paralelo; después T018/T019/T020 y luego controllers/frontend.
- US2: T026/T027/T028 en paralelo; T029 puede comenzar con los tipos, mientras T030/T031 trabajan en backend.
- US3: T033/T034 en paralelo; T037/T038 pueden avanzar en paralelo después de fijar el DTO de T033.
- US4: T040/T041 en backend y T042/T043 en frontend pueden coordinarse en paralelo.

## Parallel Example: User Story 1

```text
Task T013: entidad Equipment en backend/src/main/java/com/rentalvisualba/equipment/entity/Equipment.java
Task T014: entidades Kit y KitComponent en backend/src/main/java/com/rentalvisualba/kit/entity/
Task T015: entidad LocationZone en backend/src/main/java/com/rentalvisualba/location/entity/LocationZone.java
Task T017: DTOs validados en backend/src/main/java/com/rentalvisualba/{equipment,kit,location}/dto/
```

## Parallel Example: User Story 2

```text
Task T026: selector de zonas en frontend/components/admin/location-select.tsx
Task T027: etiquetas y colores en frontend/lib/status.ts
Task T030: transiciones y bloqueo en backend/src/main/java/com/rentalvisualba/equipment/service/EquipmentService.java
```

## Implementation Strategy

1. Completar Setup y Foundation para que la API tenga migraciones, errores, estados y auditoría confiables.
2. Entregar US1 como MVP: CRUD persistente de equipos/kits/zonas con composición y permisos.
3. Incorporar US2 para imponer las reglas de dominio y corregir el vocabulario visual.
4. Incorporar US3 para reemplazar el filtrado local por consultas paginadas server-side.
5. Incorporar US4 para cerrar la identificación estable y la edición rápida de precios.
6. Ejecutar Polish y la guía quickstart antes de considerar la feature lista.

## Phase 8: Convergence

- [X] T049 [US3] Add server-side pagination controls to `frontend/components/admin/inventory/inventory-filters.tsx`, `frontend/components/admin/inventory/inventory-table.tsx` and `frontend/hooks/use-inventory.ts` consuming the `page` metadata returned by `GET /api/v1/inventory` (FR-012, SC-002) (partial)
- [X] T050 [US3] Load all inventory pages when building category options in `frontend/hooks/use-inventory.ts` so categories outside the first 50 results remain selectable (FR-012) (partial)
- [X] T051 [US1] Return the affected equipment codes when rejecting deletion of a zone in use from `backend/src/main/java/com/rentalvisualba/location/service/LocationZoneService.java` (FR-011) (partial)
- [X] T052 [US2] Block equipment edits when there is an active rental even if `locationStatus` is stale, in `backend/src/main/java/com/rentalvisualba/equipment/service/EquipmentService.java` (FR-008, SC-004) (partial)
- [X] T053 [US2] Remove the legacy inventory states `EN_SERVICIO_TECNICO`, `BAJA`, `OPERATIVO_CON_OBSERVACIONES` and `SIN_REVISAR` from `frontend/lib/status.ts` and `frontend/lib/data.ts`, or isolate them from the inventory surface (FR-005, FR-006, FR-017) (partial)
- [X] T054 [US2] Add stable error codes for rented-equipment, optimistic-version and invalid-zone conflicts in `backend/src/main/java/com/rentalvisualba/shared/error/ApiErrorResponse.java` and `backend/src/main/java/com/rentalvisualba/shared/error/GlobalExceptionHandler.java` (FR-001, T031) (partial)
- [ ] T055 [Polish] Execute the manual scenarios in `specs/002-equipment-kits-crud/quickstart.md` and record any environment-specific corrections there (T048). Las correcciones de entorno ya están documentadas; queda pendiente la ejecución manual de UI.
