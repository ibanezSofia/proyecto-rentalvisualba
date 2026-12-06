# Tasks: Rentals Dashboard

**Input**: Design documents from `specs/003-rentals-dashboard/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`

**Tests**: Test tasks are included because the feature explicitly requires verifying calculations, authorization, and results against the real database.

## Phase 1: Setup

**Purpose**: Verify the existing project structure and test entry points.

- [X] T001 Confirm backend Maven tests, frontend build scripts, and Flyway migration order in `backend/pom.xml`, `frontend/package.json`, and `backend/src/main/resources/db/migration/`

---

## Phase 2: Foundational

**Purpose**: Add the rentals persistence foundation required by the summary and demo data.

- [ ] T002 [P] Add rental and rental-item schema with UUID keys, required FKs, timestamps, status check (`ACTIVE`, `COMPLETED`, `CANCELLED`), date check (`end_date` not earlier than `start_date`), and non-negative `NUMERIC(12,2)` totals/prices in `backend/src/main/resources/db/migration/V5__rentals_and_rental_items.sql`
- [ ] T003 [P] Add `Rental` entity with required client, status, date, total, and audit fields in `backend/src/main/java/com/rentalvisualba/rental/entity/Rental.java`
- [ ] T004 [P] Add `RentalItem` entity with required rental/equipment relations, daily price snapshot, and audit fields in `backend/src/main/java/com/rentalvisualba/rental/entity/RentalItem.java`
- [ ] T005 Add `RentalRepository` and `RentalItemRepository` queries needed for active rentals, six-month revenue and per-equipment historical counts in `backend/src/main/java/com/rentalvisualba/rental/repository/`

**Checkpoint**: Rental schema, persistence models, and aggregate query foundations are available to user stories.

---

## Phase 3: User Story 1 - Consultar un resumen real del negocio (Priority: P1) 🎯 MVP

**Goal**: Deliver database-backed KPIs and charts with explicit loading and error/retry states.

**Independent Test**: Populate PostgreSQL with known rentals/equipment, request the summary, and compare the response and rendered cards/charts with independent calculations.

### Tests for User Story 1

- [ ] T006 [P] [US1] Add service tests for current/previous month totals, six-month zero-filled series, active count, equipment availability, occupancy, and top-five activity in `backend/src/test/java/com/rentalvisualba/dashboard/service/DashboardSummaryServiceTest.java`

### Implementation for User Story 1

- [ ] T007 [US1] Define typed KPI, monthly revenue, equipment activity, and summary response DTOs in `backend/src/main/java/com/rentalvisualba/dashboard/dto/`
- [ ] T008 [US1] Implement the summary service with the documented revenue, occupancy, availability, zero-data, and six-month rules in `backend/src/main/java/com/rentalvisualba/dashboard/service/DashboardSummaryService.java`
- [ ] T009 [US1] Add `GET /api/v1/dashboard/summary` returning the typed summary in `backend/src/main/java/com/rentalvisualba/dashboard/controller/DashboardController.java`
- [ ] T010 [P] [US1] Add typed request helper and response types for `GET /api/v1/dashboard/summary` in `frontend/lib/dashboard-api.ts`
- [ ] T011 [US1] Replace static metric inputs in KPI, revenue, and equipment activity components with typed summary props in `frontend/components/admin/kpi-cards.tsx`, `frontend/components/admin/ingresos-chart.tsx`, and `frontend/components/admin/ocupacion-card.tsx`
- [ ] T012 [US1] Fetch summary data for Resumen and display loading, explicit error, retry, and successful states without mock fallback in `frontend/components/admin/dashboard-summary.tsx` and `frontend/app/admin/(mostrador)/resumen/page.tsx`

**Checkpoint**: The administrator dashboard displays values sourced from the summary response and handles loading/failure without presenting static values as real.

---

## Phase 4: User Story 3 - Restringir el resumen a usuarios autorizados (Priority: P1)

**Goal**: Protect financial and global dashboard information with backend role enforcement.

**Independent Test**: Call the endpoint without a session and as each non-admin role (expect 401/403 with no summary data); call as an administrator (expect 200).

### Tests for User Story 3

- [ ] T013 [P] [US3] Add endpoint authorization tests for unauthenticated, `RECEPCIONISTA`, `TECNICO`, and `ADMINISTRADOR` requests in `backend/src/test/java/com/rentalvisualba/dashboard/controller/DashboardControllerTest.java`

### Implementation for User Story 3

- [ ] T014 [US3] Restrict the summary controller to `ADMINISTRADOR` using method security in `backend/src/main/java/com/rentalvisualba/dashboard/controller/DashboardController.java`
- [ ] T015 [US3] Ensure unauthorized and forbidden responses are surfaced by the frontend error state without substituting mock summary data in `frontend/components/admin/dashboard-summary.tsx`

**Checkpoint**: Only an administrator can obtain the summary, enforced by the API rather than only the page guard.

---

## Phase 5: User Story 2 - Revisar alquileres activos e históricos de demostración (Priority: P2)

**Goal**: Populate a clean Postgres installation with repeatable active and historical demo rentals related to valid clients and equipment.

**Independent Test**: Apply migrations to a fresh database and verify active/history rows and relationships; re-run startup and verify no duplicate or overwritten business data.

### Tests for User Story 2

- [ ] T016 [P] [US2] Add migration verification scenarios for fresh and existing client/equipment data, active and historical rentals, valid FKs, and repeat execution in `specs/003-rentals-dashboard/quickstart.md`

### Implementation for User Story 2

- [ ] T017 [US2] Seed deterministic support client/equipment rows only when absent, then add non-overwriting active and completed demo rentals/items with stable UUIDs in `backend/src/main/resources/db/migration/V6__seed_demo_rentals.sql`
- [ ] T018 [US2] Document direct PostgreSQL checks for seeded relations, dashboard KPIs, chart aggregates, and migration history in `specs/003-rentals-dashboard/quickstart.md`

**Checkpoint**: A clean and already-populated database can apply the demo migration without invalid references, duplicate demo data, or overwriting existing business rows.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Validate the complete feature against its design and real database.

- [ ] T019 [P] Run backend tests and frontend production build; fix feature-related failures in `backend/` and `frontend/`
- [ ] T020 Run the quickstart against PostgreSQL via Docker Compose and compare summary values, chart series, and role permissions with direct database queries in `specs/003-rentals-dashboard/quickstart.md`
- [ ] T021 Update the feature checklist and plan artifacts with completed validation results in `specs/003-rentals-dashboard/checklists/requirements.md` and `specs/003-rentals-dashboard/quickstart.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup; blocks all user stories.
- **User Story 1 (Phase 3)**: Depends on Foundational.
- **User Story 3 (Phase 4)**: Depends on the summary endpoint from User Story 1.
- **User Story 2 (Phase 5)**: Depends on the rental schema from Foundational; demo values then exercise User Stories 1 and 3.
- **Polish (Phase 6)**: Depends on all stories.

### User Story Dependencies

- **US1 (P1)**: Depends on the rental schema and repositories from Foundational.
- **US3 (P1)**: Depends on the endpoint introduced by US1.
- **US2 (P2)**: Depends only on the rental schema and existing client/equipment tables; run before final real-DB validation.

### Parallel Opportunities

- T002, T003, and T004 work on separate files and can proceed in parallel.
- T006 can be written before the summary service; T010 can proceed independently from backend summary implementation.
- T013 can be written after the endpoint exists while frontend integration proceeds.
- Migration verification documentation can proceed independently from UI implementation.
- Final validation tasks should run after all implementation tasks complete.

## Implementation Strategy

### MVP First (User Story 1)

1. Complete Setup and Foundational tasks.
2. Implement and test the summary service and endpoint.
3. Connect the existing KPI and chart visuals to real endpoint data and provide loading/error/retry states.
4. Validate calculations with known PostgreSQL rows.

### Incremental Delivery

1. Deliver the database-backed summary and interface (US1).
2. Enforce administrator-only access at the endpoint and verify each role (US3).
3. Load safe, deterministic demo records and confirm fresh/repeated migrations (US2).
4. Run full backend/frontend checks and the real-Postgres quickstart.

## Notes

- Every task uses the required checklist format and includes the target file path.
- `[P]` marks tasks that can modify separate files without waiting on incomplete work.
- Demo seed records must use stable identifiers and conflict-safe insertion; never delete or overwrite non-demo business data.
- The final Postgres/permission verification is intentionally a real-database check, not only a mocked test.

---

## Phase 7: Convergence

- [X] T022 [US2] Add an idempotent Flyway migration `backend/src/main/resources/db/migration/V9__migration_excel_data.sql` that loads the Excel equipment inventory into `location_zones` and `equipment`, normalizing duplicate or inconsistent codes, categories, prices and free-text states while preserving referential integrity and advancing `equipment_code_seq` (FR-004, FR-005) (missing)
