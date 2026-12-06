# Tasks: Customer Management

**Input**: Design documents from `specs/005-customer-admin/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/clients-admin.md`, `quickstart.md`

**Tests**: Separate test-writing tasks are omitted because the specification did not explicitly request TDD or test tasks. The quickstart validation is included in the final phase.

**Organization**: Tasks are grouped by user story so the customer list, creation, editing, lifecycle controls, and navigation can be implemented and checked as incremental outcomes.

## Phase 1: Setup

**Purpose**: Prepare the existing customer schema for the management feature without losing customer identity or history.

- [X] T001 Add Flyway migration `backend/src/main/resources/db/migration/V17__customer_management.sql` to add active status defaulting to true, detect and fail clearly on existing duplicate values before applying uniqueness to display name, email, phone, and document number, and add unique constraints across active and inactive customers without merging, deleting, or rewriting existing customer data.

## Phase 2: Foundational

**Purpose**: Add the shared client lifecycle model and persistence operations required by the user stories.

- [X] T002 Add the `active` field to `backend/src/main/java/com/rentalvisualba/client/entity/Client.java` with the data-model constraint “Defaults to `true`; only administrators can change lifecycle state.” Preserve existing client IDs, relationships, risk, notes, `createdAt`, and `updatedAt`; add lifecycle methods that update `updatedAt`.
- [X] T003 Add client repository lookup and paging methods in `backend/src/main/java/com/rentalvisualba/client/repository/ClientRepository.java` needed to check the unique email, phone, and document number and find management records by lifecycle status and search text.

**Checkpoint**: Existing clients remain active after migration; the client entity and repository can support the management stories without changing historical relationships.

## Phase 3: User Story 1 - View and Search Customers (Priority: P1)

**Goal**: Let Administrators and Receptionists view and search a paginated list of active customers.

**Independent Test**: Open the Clientes management route as either allowed role; verify only active clients and the four required fields appear, searching each field filters results, pagination changes result pages, and empty/loading/error states are clear.

### Implementation for User Story 1

- [X] T004 [P] [US1] Create a paged customer-management response DTO in `backend/src/main/java/com/rentalvisualba/client/dto/ClientManagementPageResponse.java` that contains the management fields and pagination metadata, omitting internal risk and notes.
- [X] T005 [US1] Implement search across all records in the selected status before pagination in `backend/src/main/java/com/rentalvisualba/client/service/ClientService.java`; match display name, email, phone, and document number, default to active customers, and exclude inactive customers unless explicitly requested by an authorized Administrator.
- [X] T006 [US1] Add `GET /api/v1/clients/management` to `backend/src/main/java/com/rentalvisualba/client/controller/ClientController.java` with page, size, search, and status parameters; default to page 0, size 20 (maximum 100), active status, and enforce Administrator-only access to inactive records.
- [X] T007 [US1] Keep `GET /api/v1/clients` returning its existing list response shape while filtering out inactive clients in `backend/src/main/java/com/rentalvisualba/client/controller/ClientController.java` and its service path so pre-reservation selection remains compatible.
- [X] T008 [P] [US1] Add typed paginated customer-management request/response methods to `frontend/lib/clients-api.ts` while preserving the existing active-client list and create API contracts.
- [X] T009 [US1] Build the customer listing, search, and pagination UI in `frontend/components/admin/customer-management.tsx`, showing Nombre de visualización, Correo electrónico, Teléfono, and Número de documento, searching across the selected status before pagination, and rendering explicit loading, empty, and error states.

**Checkpoint**: Both authorized roles can independently use the customer list, search and pagination without exposing inactive or internal customer data.

## Phase 4: User Story 2 - Create New Customer (Priority: P1)

**Goal**: Let Administrators and Receptionists create customers with exactly the four required customer fields.

**Independent Test**: Submit a valid new customer and verify it appears in the active list and can be selected in a new pre-reservation; submit empty, invalid-email, and duplicate-field values and verify the operation is rejected with clear feedback.

### Implementation for User Story 2

- [X] T010 [US2] Validate `CreateClientRequest` in `backend/src/main/java/com/rentalvisualba/client/dto/CreateClientRequest.java`: “Required; trim surrounding whitespace” for `displayName`, “Required; trim and lowercase; valid email format” for `email`, “Required; trim surrounding whitespace” for `phone`, and “Required; trim surrounding whitespace” for `documentNumber`.
- [X] T011 [US2] Extend `ClientService.create` in `backend/src/main/java/com/rentalvisualba/client/service/ClientService.java` to normalize values, reject duplicates in display name, email, phone, or document number across active and inactive customers with a field-specific conflict, preserve the current `CLIENT_CREATED` audit event, and map database uniqueness races to a conflict response.
- [X] T012 [US2] Add the customer creation form embedded in the page in `frontend/components/admin/customer-management.tsx`, following `frontend/components/admin/employee-management.tsx`, with only Nombre de visualización, Correo electrónico, Teléfono, and Número de documento; connect it to `frontend/lib/clients-api.ts`, show validation/conflict feedback, and reset the form and refresh the active list after successful creation.

**Checkpoint**: An authorized user can create a valid customer; new clients remain selectable in pre-reservations and invalid or duplicate values do not persist.

## Phase 5: User Story 3 - Edit Customer Information (Priority: P1)

**Goal**: Let Administrators and Receptionists update the four customer fields without changing lifecycle or internal risk data.

**Independent Test**: Edit each field for an active customer and verify persistence after reload; cancel an edit and verify no changes persist; attempt invalid email and duplicate values and verify clear rejection.

### Implementation for User Story 3

- [X] T013 [US3] Add a validated update request DTO at `backend/src/main/java/com/rentalvisualba/client/dto/UpdateClientRequest.java` with `displayName` “Required; trim surrounding whitespace,” `email` “Required; trim and lowercase; valid email format,” `phone` “Required; trim surrounding whitespace,” and `documentNumber` “Required; trim surrounding whitespace”; do not accept lifecycle, risk, or notes fields.
- [X] T014 [US3] Implement customer updates in `backend/src/main/java/com/rentalvisualba/client/service/ClientService.java`, excluding the current customer from uniqueness checks while enforcing unique display name, email, phone, and document number against all other active and inactive customers; preserve audit traceability and return conflict/validation/not-found errors explicitly.
- [X] T015 [US3] Add `PATCH /api/v1/clients/{id}` to `backend/src/main/java/com/rentalvisualba/client/controller/ClientController.java`; allow Administrators and Receptionists to edit active clients and Administrators to edit inactive clients, while enforcing role restrictions server-side.
- [X] T016 [US3] Add an edit mode to the page-embedded `frontend/components/admin/customer-management.tsx` that loads selected customer values, submits the update API, prevents edits to status/risk/notes, supports cancel without persistence, and refreshes the listing after success.

**Checkpoint**: Authorized users can update permitted customer fields, while duplicate data and unauthorized edits are rejected.

## Phase 6: User Story 5 - Sidebar Integration (Priority: P1)

**Goal**: Make Clientes discoverable from desktop and mobile navigation for Administrators and Receptionists.

**Independent Test**: Sign in as Admin and Receptionist and verify Clientes is visible and navigates to the management route in both the desktop sidebar and mobile topbar; verify it is not shown for Técnico.

### Implementation for User Story 5

- [X] T017 [P] [US5] Create `frontend/app/admin/(mostrador)/clientes/page.tsx` to render `CustomerManagement` inside a `RoleGuard` allowing Administrador and Recepcionista.
- [X] T018 [P] [US5] Add the Clientes navigation link to `frontend/components/admin/admin-sidebar.tsx` and `frontend/components/admin/admin-topbar.tsx`, visible to Administrador and Recepcionista and consistent with the existing Empleados active-route behavior.

**Checkpoint**: Both authorized roles can reach the same customer-management route from desktop and mobile navigation, and Técnico cannot access it.

## Phase 7: User Story 4 - Inactivate Customer (Priority: P2)

**Goal**: Let only Administrators inactivate and reactivate customers, retaining history and keeping inactive customers out of new operations.

**Independent Test**: As Admin, inactivate a customer and verify it is absent from the active list and new pre-reservation options but remains linked to historical operations; view and reactivate it from the inactive list. As Receptionist, verify lifecycle controls are absent and server requests are forbidden.

### Implementation for User Story 4

- [X] T019 [US4] Implement inactivate/reactivate operations in `backend/src/main/java/com/rentalvisualba/client/service/ClientService.java` using the active state, preserving all client relationships, updating `updatedAt`, rejecting missing clients, and recording actor/action/client identity through the existing audit-event service.
- [X] T020 [US4] Add `PATCH /api/v1/clients/{id}/status` in `backend/src/main/java/com/rentalvisualba/client/controller/ClientController.java` with Administrator-only authorization for both lifecycle transitions and an explicit active-state request DTO in `backend/src/main/java/com/rentalvisualba/client/dto/UpdateClientStatusRequest.java`.
- [X] T021 [US4] Add inactive-list selection, administrator-only inactivation/reactivation controls, and confirmation UI to `frontend/components/admin/customer-management.tsx`; refresh the current list after status changes and display operation errors without losing customer history.

**Checkpoint**: Only Administrators can perform lifecycle transitions; inactive customers are preserved, hidden from active selection, and recoverable.

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Verify the full feature against its acceptance scenarios and maintain project consistency.

- [X] T022 [P] Review `frontend/components/admin/customer-management.tsx` for responsive layouts, accessible labels, explicit loading/empty/error/success states, and no display of internal risk or notes.
- [ ] T023 Run the scenarios in `specs/005-customer-admin/quickstart.md`, including the existing duplicate-data preflight before applying the Flyway migration, desktop/mobile navigation, role checks, active-only pre-reservation selection, and historical-link preservation.
- [ ] T024 Validate search performance using 10,000 representative customer records and repeated searches for each supported field; record the 95th-percentile response time and confirm it is under 1 second, adjusting `backend/src/main/java/com/rentalvisualba/client/repository/ClientRepository.java` query/index strategy if needed.

**Remaining validation**: T023 and T024 are intentionally unchecked. The end-to-end migration/history scenarios and the 10,000-record p95 benchmark still require an isolated PostgreSQL test dataset; the feature migration was not applied to a local database.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Migration and duplicate-data preflight; must complete before the schema is applied.
- **Foundational (Phase 2)**: Depends on Setup; entity lifecycle state and repository support block the user stories.
- **User Stories (Phase 3+)**: Depend on the Foundational phase. Follow the story dependencies below.
- **Polish (Phase 8)**: Depends on all selected user stories.

### User Story Dependencies

- **US1 (P1)**: Starts after Foundational. It establishes the customer list, management search, and active selection behavior.
- **US2 (P1)**: Depends on US1's list and API integration so create success refreshes the active list.
- **US3 (P1)**: Depends on US1 and US2; it reuses the listing and the customer form introduced for creation.
- **US5 (P1)**: Depends on the US1 management route/component; it adds entry points to the route for desktop and mobile.
- **US4 (P2)**: Depends on US1's status-filtered management listing and the Foundational lifecycle field.

### Parallel Opportunities

- In US1, T004 (response DTO) and T008 (frontend API types) can proceed in parallel; T005/T006 depend on the response and repository work.
- In US5, T017 (route) and T018 (navigation) modify separate files and can proceed in parallel after the US1 component exists.
- US4 backend lifecycle work (T019/T020) and UI status controls (T021) can proceed in parallel after the API contract is agreed; integrate only after both are complete.
- T022 can proceed after the customer-management components exist; T023 requires the complete feature.

## Parallel Example: User Story 1

```text
Task: T004 Create the paged management response DTO in backend/src/main/java/com/rentalvisualba/client/dto/ClientManagementPageResponse.java
Task: T008 Add paginated management API types in frontend/lib/clients-api.ts
```

## Implementation Strategy

### MVP First

1. Complete Setup and Foundational phases, including duplicate-data preflight and lifecycle schema.
2. Complete US1 and US5 so Admin and Receptionist can navigate to and independently use the active customer list.
3. Validate US1 against search, pagination, role access, and compatibility with the pre-reservation selection flow.

### Incremental Delivery

1. Add US2 customer creation and verify newly created customers appear in the active list and pre-reservations.
2. Add US3 customer edits and field-level uniqueness/validation feedback.
3. Add US4 Admin-only inactivation/reactivation and verify historical associations remain intact.
4. Run all validation scenarios in `quickstart.md`.
