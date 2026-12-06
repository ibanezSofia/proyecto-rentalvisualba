# Research: Customer Management

## Existing Project Findings

### Backend and persistence

- **Decision**: Extend the existing `com.rentalvisualba.client` domain rather than introduce a second customer model.
- **Rationale**: The project already has `ClientController`, `ClientService`, `ClientRepository`, DTOs, JPA entity, PostgreSQL table, customer selection, validation, and role authorization.
- **Alternatives considered**: A parallel customer-admin package or duplicate entity was rejected because it would duplicate the customer source of truth and risk breaking pre-reservation associations.

- **Decision**: Evolve the database using a new Flyway migration; retain client IDs and foreign-key relationships.
- **Rationale**: `clients` is an existing persisted entity referenced by pre-reservations. Inactivation must preserve historical associations.
- **Alternatives considered**: Physical row deletion was rejected because it would break the required history-preservation behavior and may violate foreign keys.

- **Decision**: Enforce uniqueness for email, phone, and document number across active and inactive clients; allow duplicate display names.
- **Rationale**: Different people or businesses may share a display name, while the other three fields identify duplicate records.
- **Alternatives considered**: Requiring display-name uniqueness was rejected because it prevents registering distinct clients with the same name.

- **Decision**: Before adding constraints, migration/deployment validation must detect pre-existing duplicates and stop with a clear, actionable failure rather than silently alter customer data.
- **Rationale**: Existing rows may violate the newly required display-name or phone uniqueness (or contain duplicates in other values). Automatic merging or renaming could corrupt customer identity and linked history.
- **Alternatives considered**: Automatically deleting, merging, or changing duplicate values was rejected because ownership and correct field values cannot be inferred safely. Reconcile conflicting data explicitly before applying the constraint migration.

- **Decision**: Add an active/inactive lifecycle state and use inactivation/reactivation instead of physical deletion.
- **Rationale**: The user selected inactivation with history preservation, separate inactive-customer access for administrators, and reactivation.
- **Alternatives considered**: Physical deletion and permanent non-reversible hiding were rejected by the clarified lifecycle behavior.

- **Decision**: Normalize submitted values consistently before duplicate checks: trim text values and lowercase email, matching the existing client-creation behavior; enforce uniqueness on those stored normalized values.
- **Rationale**: The existing service already trims customer fields and lowercases email. Reuse this behavior to avoid inconsistent validation between creation, editing, and uniqueness checks.
- **Alternatives considered**: Introducing additional phone-format or locale-dependent display-name normalization was not selected because the existing domain has no such canonicalization rule.

### API and authorization

- **Decision**: Keep the existing active-client selection endpoint usable by pre-reservations and exclude inactive clients from new-operation selection.
- **Rationale**: Pre-reservation code already consumes `GET /api/v1/clients` as a list; preserving its response shape avoids a breaking contract change. Admin list/search/pagination and status filtering can use a separate management endpoint.
- **Alternatives considered**: Changing the existing list response to a paginated envelope was rejected because it would break existing selection callers.

- **Decision**: Apply role checks on the server: Admin and Receptionist can list active customers, create, and update; only Admin can list inactive customers, inactivate, or reactivate.
- **Rationale**: The existing controller already uses Spring Security role annotations for Admin and Receptionist, and employee administration demonstrates that UI visibility alone is not an authorization boundary.
- **Alternatives considered**: Frontend-only permission checks were rejected because they do not prevent direct API access.

- **Decision**: Use the existing audit-event service for customer mutation traceability.
- **Rationale**: The current client creation flow records `CLIENT_CREATED`; mutations should follow that audit mechanism instead of adding actor columns to the customer entity.
- **Alternatives considered**: New parallel audit storage and untracked entity changes were rejected to preserve the established audit mechanism.

### Frontend and validation

- **Decision**: Implement the customer screen as a Next.js App Router route with React/TypeScript and match the employee-management interaction and styling patterns.
- **Rationale**: The repository already uses Next.js, React 19, TypeScript, shared UI components, and a dedicated employee page/component.
- **Alternatives considered**: A new frontend framework or an alternate visual system was rejected by the project constitution and the user's request.

- **Decision**: Add Clientes navigation to both `AdminSidebar` and `AdminTopbar`, with the same access visibility for Admin and Receptionist.
- **Rationale**: The current backoffice has distinct desktop and mobile navigation surfaces; adding only the sidebar would leave the route undiscoverable on mobile.
- **Alternatives considered**: Desktop-only navigation was rejected to preserve responsive UX.

- **Decision**: Use separate API contracts for active selection versus paginated administrative search.
- **Rationale**: The selection flow needs a simple list while the admin view needs paginated, searchable data and an admin-only inactive view. Separate shapes preserve compatibility and clear authorization behavior.
- **Alternatives considered**: Loading all records into the browser for the management table was rejected because it would undermine the stated pagination and search target.

## Resolved Unknowns

No implementation-critical unknowns remain. The unique-constraint migration requires an explicit duplicate-data preflight because existing data cannot be safely reconciled automatically.
