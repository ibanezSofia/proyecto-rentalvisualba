---

description: "Task list for employee login, fixed roles, authorization and check-in"
---

# Tasks: Login y permisos de empleados

**Input**: Design documents from `specs/001-employee-role-access/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Tests**: The specification requires independently verifiable acceptance scenarios and the project constitution requires relevant tests, so backend contract/integration tests and frontend validation tasks are included.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Create the backend and establish the frontend integration boundary.

- [X] T001 Create the Spring Boot backend project structure in `backend/pom.xml` and `backend/src/main/java/` with Java 17+, Spring Boot 3, Web, Validation, Data JPA, Security and PostgreSQL dependencies
- [X] T002 [P] Configure backend environment and test database settings through `backend/src/main/resources/application.yml` and environment variables consumed by the integration tests, without a separate `application-test.yml`
- [X] T003 [P] Create frontend API client boundary with `credentials: "include"` in `frontend/lib/api.ts`
- [X] T004 [P] Define canonical frontend role types in `frontend/lib/auth.ts`
- [X] T005 Configure backend/frontend origins, cookie settings and non-secret API URL configuration in `backend/src/main/java/com/rentalvisualba/security/SecurityConfig.java`, `frontend/lib/api.ts`, `frontend/next.config.mjs` and `frontend/.env.example`

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Establish persistence, security, errors and audit infrastructure required by every story.

**âš ï¸ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T006 Implement `createdAt` and `updatedAt` timestamps through JPA lifecycle callbacks in `backend/src/main/java/com/rentalvisualba/employee/entity/Employee.java`, `backend/src/main/java/com/rentalvisualba/equipment/entity/Equipment.java`, `backend/src/main/java/com/rentalvisualba/kit/entity/Kit.java` and `backend/src/main/java/com/rentalvisualba/location/entity/LocationZone.java`
- [X] T007 [P] Create global DTO validation and error response handling for `400`, `401`, `403`, `404` and `409` in `backend/src/main/java/com/rentalvisualba/shared/error/GlobalExceptionHandler.java` and `backend/src/main/java/com/rentalvisualba/shared/error/ApiErrorResponse.java`
- [X] T008 [P] Create `EmployeeRole` enum with exactly `ADMINISTRADOR`, `RECEPCIONISTA` and `TECNICO` in `backend/src/main/java/com/rentalvisualba/employee/entity/EmployeeRole.java`
- [X] T009 Create `Employee` JPA entity and repository with UUID id, required normalized unique email, required display name, exactly one fixed role, active flag, password hash and audited timestamps in `backend/src/main/java/com/rentalvisualba/employee/entity/Employee.java` and `backend/src/main/java/com/rentalvisualba/employee/repository/EmployeeRepository.java`
- [X] T010 [P] Create `AuditEvent` entity and repository with UUID id, actor id, action, resource type/id, occurred timestamp and controlled metadata without secrets in `backend/src/main/java/com/rentalvisualba/audit/entity/AuditEvent.java` and `backend/src/main/java/com/rentalvisualba/audit/repository/AuditEventRepository.java`
- [X] T011 Create audit service for employee/role mutations, device deletion and return state transitions in `backend/src/main/java/com/rentalvisualba/audit/service/AuditEventService.java`
- [X] T012 Implement Spring Security session configuration with HttpOnly/Secure/SameSite cookie, CSRF for mutations, restricted CORS, inactive-account rejection and BCrypt or Argon2id password encoding in `backend/src/main/java/com/rentalvisualba/security/SecurityConfig.java`
- [X] T013 [P] Create database migration baseline for employees, audit events and session storage in `backend/src/main/resources/db/migration/V1__employee_auth_baseline.sql`
- [X] T014 Create typed frontend session/profile state and unauthorized handling in `frontend/lib/auth.ts` and `frontend/components/admin/auth-guard.tsx`

**Checkpoint**: Backend security, persistence, error contracts and frontend API/session boundaries are ready for independent user stories.

## Phase 3: User Story 1 - Ingreso seguro al backoffice (Priority: P1) ðŸŽ¯ MVP

**Goal**: Active employees created by an administrator can log in and log out, receive their role, and lose access when invalidated.

**Independent Test**: Use one active test employee per fixed role, verify successful login redirects to the role workspace, invalid credentials/inactive accounts return the same safe failure, and logout blocks protected access.

### Tests for User Story 1

- [X] T015 [P] [US1] Add authentication contract tests for `POST /api/v1/auth/login`, `POST /api/v1/auth/logout` and `GET /api/v1/auth/me` in `backend/src/test/java/com/rentalvisualba/auth/AuthApiContractTest.java` using the response shapes in `specs/001-employee-role-access/contracts/auth-api.md`
- [X] T016 [P] [US1] Add authentication service tests for normalized unique email, fixed role profile, inactive employee rejection, generic invalid-credential errors and password hashing in `backend/src/test/java/com/rentalvisualba/auth/AuthServiceTest.java`
- [X] T017 [P] [US1] Add frontend login flow tests for login-only mode, loading/error/success states and role redirect in `frontend/components/admin/login-form.test.tsx`

### Implementation for User Story 1

- [X] T018 [US1] Create authentication request/response DTOs with required email/password validation and safe employee profile fields in `backend/src/main/java/com/rentalvisualba/auth/dto/`
- [X] T019 [US1] Implement session-backed authentication service with generic invalid-credential response, active-account check, password encoder and role profile in `backend/src/main/java/com/rentalvisualba/auth/service/AuthService.java`
- [X] T020 [US1] Implement login/logout/current-user endpoints and secure session cookie behavior in `backend/src/main/java/com/rentalvisualba/auth/controller/AuthController.java`
- [X] T021 [US1] Replace browser `localStorage` authentication with backend API calls and typed session loading in `frontend/lib/auth.ts` and `frontend/lib/api.ts`
- [X] T022 [US1] Remove employee auto-registration and render login-only mode using the existing visual structure in `frontend/components/admin/login-form.tsx`
- [X] T023 [US1] Update protected admin layout to load `/api/v1/auth/me`, redirect unauthenticated users, show explicit loading/error states and preserve role context in `frontend/app/admin/(mostrador)/layout.tsx` and `frontend/components/admin/auth-guard.tsx`

**Checkpoint**: US1 is independently usable and demonstrates secure login/logout for all three roles.

## Phase 4: User Story 2 - OperaciÃ³n completa del administrador (Priority: P1)

**Goal**: An administrator can manage employees, fixed roles, locations, devices and financial/operational areas, with every sensitive mutation audited.

**Independent Test**: Log in as an administrator, list/create/update/activate/deactivate employees, manage fixed role assignments and locations, and execute permitted inventory/financial actions; verify audit entries and safe rejection for non-admin roles.

### Tests for User Story 2

- [X] T024 [P] [US2] Add employee API contract tests for `GET/POST/PATCH /api/v1/employees` and `403` responses for non-admin roles in `backend/src/test/java/com/rentalvisualba/employee/EmployeeApiContractTest.java`
- [X] T025 [P] [US2] Add employee service tests for unique normalized email, required display name, fixed role enum, activation/deactivation and audit events in `backend/src/test/java/com/rentalvisualba/employee/EmployeeServiceTest.java`
- [X] T026 [P] [US2] Add frontend administrator navigation/route tests for employee and financial visibility in `frontend/components/admin/admin-sidebar.test.tsx` and `frontend/components/admin/role-guard.test.tsx`

### Implementation for User Story 2

- [X] T027 [P] [US2] Create employee request/response DTOs excluding password hashes and enforcing required email, display name and one of the three fixed roles in `backend/src/main/java/com/rentalvisualba/employee/dto/`
- [X] T028 [US2] Implement administrator-only employee service for list/create/update/activate/deactivate, role assignment and audit events in `backend/src/main/java/com/rentalvisualba/employee/service/EmployeeService.java`
- [X] T029 [US2] Implement administrator-only employee endpoints with pagination and `401`/`403`/`409` responses in `backend/src/main/java/com/rentalvisualba/employee/controller/EmployeeController.java`
- [X] T030 [P] [US2] Create `LocationZone` entity/repository/service/controller with required unique name, active flag, audited timestamps and administrator-only configuration in `backend/src/main/java/com/rentalvisualba/location/`
- [X] T031 [P] [US2] Use the equipment inventory service and controllers that permit administrator mutations, reject unauthorized deletion and preserve separate stock/technical status axes in `backend/src/main/java/com/rentalvisualba/equipment/`
- [X] T032 [US2] Add typed administrator employee management and role-aware navigation in `frontend/app/admin/(mostrador)/empleados/page.tsx`, `frontend/components/admin/employee-management.tsx` and `frontend/components/admin/admin-sidebar.tsx`
- [X] T033 [US2] Add the role-aware location/device inventory screen with administrator-only delete and location-write actions in `frontend/app/admin/(mostrador)/inventario/page.tsx` and `frontend/components/admin/inventario-tabla.tsx`
- [X] T034 [US2] Add administrator-only financial route guards and data boundaries without exposing finance to non-admin roles in `frontend/app/admin/(mostrador)/resumen/page.tsx` and `frontend/components/admin/role-guard.tsx`

**Checkpoint**: US1 and US2 both work independently; administrator management and auditability are verifiable without enabling non-admin access.

## Phase 5: User Story 3 - OperaciÃ³n de recepciÃ³n sin privilegios sensibles (Priority: P1)

**Goal**: A receptionist can perform the explicitly allowed operational work while every forbidden device, location, employee, permission and financial action is denied.

**Independent Test**: Log in as a receptionist, complete allowed client/reservation/rental/delivery/return updates, then attempt every forbidden route and direct request and verify no data is returned or mutated.

### Tests for User Story 3

- [X] T035 [P] [US3] Add authorization matrix integration tests covering receptionist allowed operations and `403` for device deletion, location creation/modification, employees/permissions and finance in `backend/src/test/java/com/rentalvisualba/security/ReceptionistAuthorizationTest.java`
- [X] T036 [P] [US3] Add frontend receptionist navigation tests ensuring allowed operational routes are visible and forbidden routes are absent in `frontend/components/admin/receptionist-navigation.test.tsx`

### Implementation for User Story 3

- [X] T037 [US3] Consolidate the backend role authorization rules in the existing `@PreAuthorize` declarations across `backend/src/main/java/com/rentalvisualba/{client,equipment,kit,inventory,location,employee,dashboard,returnoperation}/controller/`
- [X] T038 [US3] Apply backend authorization and audit checks to the existing client/equipment/kit/location/employee/return controllers and services in `backend/src/main/java/com/rentalvisualba/`, including the missing client mutation audit and rental/delivery operations
- [X] T039 [US3] Explicitly reject receptionist device deletion, location writes, employee/permission management and financial reads in `backend/src/main/java/com/rentalvisualba/equipment/controller/EquipmentController.java`, `kit/controller/KitController.java`, `location/controller/LocationZoneController.java`, `employee/controller/EmployeeController.java` and `dashboard/controller/DashboardController.java`
- [X] T040 [US3] Build typed receptionist navigation and forbidden-route handling for allowed operational pages in `frontend/components/admin/admin-sidebar.tsx`, `frontend/components/admin/admin-topbar.tsx` and `frontend/components/admin/role-guard.tsx`
- [X] T041 [US3] Remove financial data from receptionist responses and protect the financial route in `frontend/app/admin/(mostrador)/resumen/page.tsx` and `frontend/components/admin/role-guard.tsx`
- [X] T042 [US3] Keep new rental registration disabled for this delivery while preserving receptionist read/update contracts for existing rentals in `frontend/app/admin/(mostrador)/alquileres/page.tsx` and `frontend/lib/auth.ts`

**Checkpoint**: All receptionist acceptance scenarios pass, including direct URL/request denial and no financial data exposure.

## Phase 6: User Story 4 - Registro de devoluciÃ³n por el tÃ©cnico (Priority: P2)

**Goal**: A technician can see only assigned equipment and complete `Registrar devoluciÃ³n` with deterministic state transitions and audit history.

**Independent Test**: Log in as a technician, complete a pending return with all-true and mixed-false checklists, verify both device outcomes, then retry incomplete/duplicate/non-pending returns and confirm no mutation.

### Tests for User Story 4

- [X] T043 [P] [US4] Add return API contract coverage for `GET /api/v1/returns/assigned` and `POST /api/v1/returns/{returnId}/check-in` in `backend/src/test/java/com/rentalvisualba/returnoperation/ReturnDatabaseIntegrationTest.java`
- [X] T044 [P] [US4] Add transactional return service coverage for all-true `EN_DEPOSITO` + `OPTIMO`, any-false `EN_TALLER` + `EN_REVISION_TECNICA`, required observations, duplicate rejection and audit event creation in `backend/src/test/java/com/rentalvisualba/returnoperation/ReturnDatabaseIntegrationTest.java`
- [X] T045 [P] [US4] Add frontend technician flow tests for assigned equipment, required checklist, observations and state result messaging in `frontend/components/admin/return-registration.test.tsx`

### Implementation for User Story 4

- [X] T046 [P] [US4] Reuse `Equipment` as the device and create `ReturnOperation` entity/repository with UUID references, required checklist booleans and completed-state audit fields in `backend/src/main/java/com/rentalvisualba/returnoperation/` and `backend/src/main/resources/db/migration/V7__return_operations.sql`
- [X] T047 [US4] Implement technician-only return service as one transaction, requiring a pending return and all three booleans; require observations when any answer is false, create audit events and complete the rental when no items remain in `backend/src/main/java/com/rentalvisualba/returnoperation/service/ReturnService.java`
- [X] T048 [US4] Implement assigned-equipment and check-in endpoints with DTO validation and role enforcement in `backend/src/main/java/com/rentalvisualba/returnoperation/controller/ReturnController.java`
- [X] T049 [US4] Implement the technician `Registrar devoluci��n` route with typed API client in `frontend/lib/returns-api.ts`, `frontend/app/admin/(mostrador)/devoluciones/page.tsx` and `frontend/components/admin/return-registration.tsx`
- [X] T050 [US4] Restrict technician navigation to Panel and Devoluciones and enforce the route with `RoleGuard` in `frontend/components/admin/admin-sidebar.tsx`, `frontend/components/admin/admin-topbar.tsx` and `frontend/components/admin/role-guard.tsx`
- [X] T051 [US4] Add explicit loading, empty, validation, duplicate-return and forbidden states to the technician return flow in `frontend/components/admin/return-registration.tsx`

**Checkpoint**: All four user stories are independently verifiable; technician check-in is transactional and auditable.

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Harden the complete feature and validate the documented quickstart.

- [X] T052 [P] Remove `typescript.ignoreBuildErrors` and fix surfaced strict TypeScript errors in `frontend/next.config.mjs` and affected `frontend/` files
- [X] T053 [P] Add security regression coverage for inactive-session rejection, generic login errors, CSRF/CORS/cookie settings and direct unauthorized requests in `backend/src/test/java/com/rentalvisualba/security/SecurityRegressionTest.java`
- [X] T054 [P] Add frontend error-boundary and session-expiration handling without leaking restricted response data in `frontend/components/admin/auth-guard.tsx` and `frontend/lib/api.ts`
- [X] T055 Verify API DTOs never expose JPA entities, password hashes or financial fields to non-admin responses in `backend/src/main/java/com/rentalvisualba/`
- [X] T056 Verify all employee/role, device deletion and return state mutations create actor/time audit records in `backend/src/main/java/com/rentalvisualba/audit/`
- [X] T057 Run the end-to-end scenarios in `specs/001-employee-role-access/quickstart.md` and record any environment-specific setup corrections in `specs/001-employee-role-access/quickstart.md`

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies; T002-T005 can run in parallel after T001 where their files are independent.
- **Foundational (Phase 2)**: Depends on Phase 1; T007, T008, T010 and T013 can run in parallel, while T009, T011, T012 and T014 use the shared foundation.
- **User Stories**: Depend on Phase 2. US1 is the MVP and should complete before role-aware UI work. US2 and US3 can proceed in parallel after US1's session contract exists. US4 can proceed in parallel with US2/US3 after the shared security foundation, but integrates with device/return data.
- **Polish (Phase 7)**: Depends on all desired user stories.

### User Story Dependencies

- **US1 (P1)**: Depends only on Foundational; MVP.
- **US2 (P1)**: Depends on US1 session/profile contract for administrator identification; otherwise independently testable.
- **US3 (P1)**: Depends on US1 session/profile contract; authorization rules are independent of US2 implementation.
- **US4 (P2)**: Depends on Foundational and the shared device/return persistence; does not depend on receptionist features.

### Parallel Opportunities

- After T001: T002, T003 and T004 can run in parallel; T005 follows their configuration boundaries.
- In Foundational: T007, T008, T010 and T013 can run in parallel.
- After US1: US2 employee/location work, US3 authorization/navigation work and US4 return work can be assigned to separate contributors.
- Within US2: T030, T031 and T032 can run in parallel after role/security contracts are available.
- Within US4: T043, T044 and T045 can be prepared in parallel before T047-T051.

## Parallel Example: User Story 1

```text
Task: "T015 [P] [US1] Add authentication contract tests in backend/src/test/java/com/rentalvisualba/auth/AuthApiContractTest.java"
Task: "T016 [P] [US1] Add authentication service tests in backend/src/test/java/com/rentalvisualba/auth/AuthServiceTest.java"
Task: "T017 [P] [US1] Add frontend login flow tests in frontend/components/admin/login-form.test.tsx"
```

## Parallel Example: User Story 2

```text
Task: "T024 [P] [US2] Add employee API contract tests in backend/src/test/java/com/rentalvisualba/employee/EmployeeApiContractTest.java"
Task: "T026 [P] [US2] Add frontend administrator navigation tests in frontend/components/admin/role-access.test.tsx"
Task: "T030 [P] [US2] Create Location feature in backend/src/main/java/com/rentalvisualba/location/"
```

## Parallel Example: User Story 3

```text
Task: "T035 [P] [US3] Add receptionist authorization integration tests in backend/src/test/java/com/rentalvisualba/security/ReceptionistAuthorizationTest.java"
Task: "T036 [P] [US3] Add receptionist navigation tests in frontend/components/admin/receptionist-navigation.test.tsx"
```

## Parallel Example: User Story 4

```text
Task: "T043 [P] [US4] Add return API contract tests in backend/src/test/java/com/rentalvisualba/returnoperation/ReturnApiContractTest.java"
Task: "T044 [P] [US4] Add transactional return service tests in backend/src/test/java/com/rentalvisualba/returnoperation/ReturnServiceTest.java"
Task: "T045 [P] [US4] Add technician flow tests in frontend/components/admin/return-registration.test.tsx"
```

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup.
2. Complete Phase 2: Foundational.
3. Complete Phase 3: User Story 1.
4. Validate login/logout, inactive-account rejection, safe errors and role profile independently.
5. Stop for review before enabling administrator or operational screens.

### Incremental Delivery

1. Add US2 to make administrator employee/role management usable.
2. Add US3 to enforce receptionist boundaries around operational work.
3. Add US4 to deliver technician check-in and deterministic inventory transitions.
4. Run Phase 7 security, type-check and quickstart validation before release.

## Phase 8: Convergence

- [X] T058 [US3] Add audit recording for client mutations in `backend/src/main/java/com/rentalvisualba/client/service/ClientService.java` and enforce receptionist/admin guards (FR-005)
- [X] T059 [US3] Enforce role checks and audit for rental/delivery mutations in `backend/src/main/java/com/rentalvisualba/rental/` and `backend/src/main/java/com/rentalvisualba/client/controller/ClientController.java` (FR-005, FR-015)
- [X] T060 [US3] Apply explicit authorization and audit to existing rental/delivery flows per `backend/src/main/java/com/rentalvisualba/rental/` controllers/services (FR-005)
- [X] T061 [US1] Add authentication contract tests `backend/src/test/java/com/rentalvisualba/auth/AuthApiContractTest.java`, service tests `backend/src/test/java/com/rentalvisualba/auth/AuthServiceTest.java`
- [X] T062 [US2] Add employee API contract tests `backend/src/test/java/com/rentalvisualba/employee/EmployeeApiContractTest.java` and service tests `backend/src/test/java/com/rentalvisualba/employee/EmployeeServiceTest.java`
- [X] T063 [US3] Add receptionist authorization integration tests `backend/src/test/java/com/rentalvisualba/security/ReceptionistAuthorizationTest.java` and security regression tests `backend/src/test/java/com/rentalvisualba/security/SecurityRegressionTest.java`
- [X] T064 [US1] Add frontend login flow tests `frontend/components/admin/login-form.test.tsx`
- [X] T065 [US2] Add frontend administrator navigation tests `frontend/components/admin/admin-sidebar.test.tsx` and `frontend/components/admin/role-guard.test.tsx`
- [X] T066 [US3] Add frontend receptionist navigation tests `frontend/components/admin/receptionist-navigation.test.tsx`
- [X] T067 [US4] Add frontend technician flow tests `frontend/components/admin/return-registration.test.tsx`
- [X] T068 [US3] Ensure new rental creation remains disabled for unauthorized roles and enforce UI constraints in `frontend/app/admin/(mostrador)/alquileres/page.tsx` (FR-015)

Nota: no existen controllers/servicios mutables de alquileres o entregas en `backend/src/main/java/com/rentalvisualba/rental/`; la única mutación de alquileres es el check-in de devolución, cubierto por `ReturnService`/`ReturnController` con rol `TECNICO` y auditoría.

## Phase 9: Convergence

- [X] T069 [US3] Restringir `POST` y `PUT` de `/api/v1/equipment` a `ADMINISTRADOR` en `backend/src/main/java/com/rentalvisualba/equipment/controller/EquipmentController.java`, manteniendo la lectura para `ADMINISTRADOR` y `RECEPCIONISTA` (FR-003, T039) (contradicts)
- [X] T070 [US3] Restringir `POST` y `PUT` de `/api/v1/kits` a `ADMINISTRADOR` en `backend/src/main/java/com/rentalvisualba/kit/controller/KitController.java` para que la UI de alta no dependa solo de ocultar controles (FR-003, T039) (contradicts)
- [X] T071 [US3] Ocultar `Agregar Dispositivo` y `Agregar Kit` para roles distintos de `ADMINISTRADOR` en `frontend/components/admin/inventario-tabla.tsx`, conservando `RoleGuard` en `frontend/app/admin/(mostrador)/inventario/page.tsx` (FR-007, T033) (partial)
- [X] T072 [US3] Agregar cobertura de autorización que rechace `POST`/`PUT` de equipos y kits con `RECEPCIONISTA` en `backend/src/test/java/com/rentalvisualba/security/ReceptionistAuthorizationTest.java` (FR-008, T035) (missing)


