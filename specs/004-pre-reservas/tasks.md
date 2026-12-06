# Tasks: Pre-reservas persistentes

**Input**: Design documents from `/specs/004-pre-reservas/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Incluidos porque el proyecto exige verificar integridad, disponibilidad y permisos.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Crear el espacio de la feature y confirmar el estado de partida.

- [ ] T001 Crear la estructura documental de `specs/004-pre-reservas/` y apuntar `.specify/feature.json` a la feature 004
- [ ] T002 Verificar que las migraciones existentes llegan a V9 y que V10 será la siguiente versión sin modificar V1–V9

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Persistencia y contratos base que bloquean todas las historias.

- [ ] T003 Crear `backend/src/main/resources/db/migration/V10__pre_reservations.sql` con `pre_reservations` y `pre_reservation_items`, FKs a `clients` y `equipment`, checks de estado/fechas/importes, índices y carga demo idempotente
- [ ] T004 [P] Crear `backend/src/main/java/com/rentalvisualba/prereservation/entity/PreReservationStatus.java`
- [ ] T005 [P] Crear `backend/src/main/java/com/rentalvisualba/prereservation/entity/PreReservation.java` con auditoría `createdAt`/`updatedAt` y relación a ítems
- [ ] T006 [P] Crear `backend/src/main/java/com/rentalvisualba/prereservation/entity/PreReservationItem.java` con FK a `Equipment`, precio diario y unicidad por pre-reserva
- [ ] T007 Crear `backend/src/main/java/com/rentalvisualba/prereservation/repository/PreReservationRepository.java` con listado detallado y consultas de solapamiento con alquileres/pre-reservas
- [ ] T008 [P] Crear `backend/src/main/java/com/rentalvisualba/prereservation/dto/PreReservationRequests.java`
- [ ] T009 [P] Crear `backend/src/main/java/com/rentalvisualba/prereservation/dto/PreReservationResponse.java`

---

## Phase 3: User Story 1 - Gestionar pre-reservas persistidas (Priority: P1) MVP

**Goal**: Alta, listado y edición de pre-reservas desde el panel, persistidas en PostgreSQL.

**Independent Test**: Crear una pre-reserva desde el panel, recargar y verificar que se mantiene.

### Tests for User Story 1

- [ ] T010 [P] [US1] Agregar pruebas de servicio para alta/listado/edición en `backend/src/test/java/com/rentalvisualba/prereservation/PreReservationServiceTest.java`
- [ ] T011 [P] [US1] Agregar cobertura de autorización de recepcionista en `backend/src/test/java/com/rentalvisualba/security/ReceptionistAuthorizationTest.java`

### Implementation for User Story 1

- [ ] T012 [US1] Implementar `backend/src/main/java/com/rentalvisualba/prereservation/service/PreReservationService.java` con validación de cliente/equipos, mapeo a DTO y auditoría
- [ ] T013 [US1] Implementar `backend/src/main/java/com/rentalvisualba/prereservation/controller/PreReservationController.java` con `GET`, `POST` y `PUT` restringidos a `ADMINISTRADOR`/`RECEPCIONISTA`
- [ ] T014 [P] [US1] Crear `frontend/lib/clients-api.ts` para listar clientes existentes
- [ ] T015 [P] [US1] Crear `frontend/lib/pre-reservas-api.ts` con listado, alta, edición y decisión
- [ ] T016 [US1] Actualizar `frontend/lib/pre-reservas.ts` con `clientId`, `equipmentIds`, `estado`, `resolveEquipmentIds` y eliminación de la semilla/localStorage
- [ ] T017 [US1] Conectar `frontend/components/admin/pre-reservas-panel.tsx` a la API, con carga, error, guardado y recarga
- [ ] T018 [US1] Actualizar `frontend/components/admin/pre-reserva-form.tsx` para seleccionar cliente existente y resolver nombres/kits a IDs de equipo

**Checkpoint**: El panel ya no usa localStorage y las pre-reservas sobreviven a la recarga.

---

## Phase 4: User Story 2 - Autorizar sin dobles reservas (Priority: P2)

**Goal**: Calcular conflictos en backend e impedir autorizaciones inválidas.

**Independent Test**: Crear dos pre-reservas solapadas y verificar que la segunda no se puede autorizar.

### Tests for User Story 2

- [ ] T019 [P] [US2] Agregar pruebas de conflicto y rechazo de autorización en `backend/src/test/java/com/rentalvisualba/prereservation/PreReservationServiceTest.java`

### Implementation for User Story 2

- [ ] T020 [US2] Implementar cálculo de disponibilidad y decisión `AUTORIZADA`/`RECHAZADA` en `backend/src/main/java/com/rentalvisualba/prereservation/service/PreReservationService.java`
- [ ] T021 [US2] Agregar `PATCH /api/v1/pre-reservations/{id}/decision` en `backend/src/main/java/com/rentalvisualba/prereservation/controller/PreReservationController.java`
- [ ] T022 [US2] Conectar botones Autorizar/Rechazar de `frontend/components/admin/pre-reservas-panel.tsx` a la API y mostrar errores de conflicto

**Checkpoint**: Las autorizaciones con solapamiento se rechazan y el panel muestra el motivo.

---

## Phase 5: User Story 3 - Mantener trazabilidad y nombres consistentes (Priority: P3)

**Goal**: Auditoría completa y documentación de nombres del plan.

**Independent Test**: Revisar auditoría tras una operación y validar la tabla de correspondencia.

### Implementation for User Story 3

- [ ] T023 [P] [US3] Documentar la correspondencia de nombres en `specs/004-pre-reservas/plan-name-alignment.md` y `specs/003-rentals-dashboard/data-model.md`
- [ ] T024 [US3] Asegurar auditoría `PRE_RESERVATION_CREATED`, `PRE_RESERVATION_UPDATED`, `PRE_RESERVATION_AUTHORIZED` y `PRE_RESERVATION_REJECTED` en `PreReservationService`

**Checkpoint**: Cada operación deja trazabilidad y el plan no contradice el esquema real.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Validación final.

- [ ] T025 Ejecutar `mvn test` en `backend/` y corregir fallos de la feature
- [ ] T026 Ejecutar `pnpm test` y `pnpm build` en `frontend/` y corregir fallos de la feature
- [ ] T027 Validar V1–V10 en una base PostgreSQL limpia y confirmar que una segunda carga demo no duplica pre-reservas
- [ ] T028 Actualizar `specs/004-pre-reservas/quickstart.md` con los resultados de validación

---

## Dependencies & Execution Order

- **Setup**: sin dependencias.
- **Foundational**: depende de Setup y bloquea todas las historias.
- **US1**: depende de Foundational.
- **US2**: depende de US1 para disponibilidad y decisión.
- **US3**: depende de US1/US2 para auditar las operaciones existentes.
- **Polish**: depende de todas las historias.

## Parallel Opportunities

- T004, T005, T006, T008 y T009 pueden ejecutarse en paralelo.
- T010 y T011 pueden ejecutarse en paralelo.
- T014 y T015 pueden ejecutarse en paralelo.
- T023 puede ejecutarse en paralelo con las pruebas finales.

## Implementation Strategy

1. Completar Foundational y validar la migración.
2. Entregar US1 (MVP) con panel persistido.
3. Agregar US2 con conflictos y decisiones.
4. Cerrar US3 con auditoría y documentación.
5. Ejecutar la validación final y actualizar quickstart.
