# Feature Specification: Customer Management Admin Interface

**Feature Branch**: `Feature/Administracion-de-clientes`

**Created**: 2026-11-04

**Status**: Draft

**Input**: User description: "Create customer management admin interface similar to the employee management interface. Add 'Clientes' section to sidebar. Customers already exist in the database. Fields: Display Name, Email, Phone, Document Number. Access: Admin and Receptionist can view/modify, only Admin can delete."

## Clarifications

### Session 2026-11-04

- Q: ¿Qué debe ocurrir al eliminar un cliente que tiene pre-reservas, reservas o alquileres asociados? → A: Inactivar u ocultar el cliente y conservar el historial.
- Q: ¿Qué regla de duplicados debemos aplicar al correo electrónico y al número de documento? → A: Todos los campos del cliente deben ser únicos.
- Q: ¿Cómo quieres que se muestren y gestionen los clientes inactivos en «Clientes»? → A: Mostrar activos por defecto; el administrador puede consultar y reactivar inactivos por separado.
- Q: ¿La regla de unicidad de los cuatro campos también debe aplicarse a los clientes inactivos? → A: Mantener la unicidad entre todos los clientes, incluidos los inactivos.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - View and Search Customers (Priority: P1)

An administrator or receptionist needs to view all registered customers in the system and search for specific customers to manage their information or process rentals.

**Why this priority**: This is the foundational read operation. Without the ability to view and search customers, no other customer management operations can be performed. It's critical for daily operations like processing pre-reservations and rentals.

**Independent Test**: Can be tested by navigating to the Clientes section and verifying that a list of customers displays with search functionality working independently.

**Acceptance Scenarios**:

1. **Given** a user with Admin or Receptionist role is logged in, **When** they navigate to the Clientes section in the sidebar, **Then** a list of active customers is displayed with their Display Name, Email, Phone, and Document Number visible.
2. **Given** a customer list is displayed, **When** the user searches by any field (Display Name, Email, Phone, or Document Number), **Then** the system filters all customers in the selected status by that field before pagination and displays all matching results across pages.
3. **Given** the customer list is displayed, **When** there are no search results, **Then** the system shows a clear "No results found" message.

---

### User Story 2 - Create New Customer (Priority: P1)

An administrator or receptionist needs to create a new customer record in the system with required information: Display Name, Email, Phone, and Document Number.

**Why this priority**: Creation of new customer records is essential for on-boarding new clients and handling customers who don't exist in the system yet (similar to the "+ Nueva pre-reserva" flow that currently exists). This enables the complete customer lifecycle.

**Independent Test**: Can be tested by filling the create form embedded in the Clientes page, submitting the required fields, and verifying the new customer appears in the customer list.

**Acceptance Scenarios**:

1. **Given** a user with Admin or Receptionist role is on the Clientes page, **When** they open the new-customer form, **Then** the form is displayed in the page following the employee-management layout and contains Display Name, Email, Phone, and Document Number fields.
2. **Given** the customer creation form is displayed, **When** the user fills all required fields with valid data and saves, **Then** the new customer is created, the form resets, and the active list refreshes to show the new customer.
3. **Given** the customer creation form is displayed, **When** the user leaves required fields empty and attempts to save, **Then** validation errors are displayed next to the affected fields.
4. **Given** the customer creation form is displayed, **When** the user enters invalid email format, **Then** an email validation error is shown.
5. **Given** a new customer has been created successfully, **When** the user creates a pre-reservation, **Then** the customer appears among the selectable clients.

---

### User Story 3 - Edit Customer Information (Priority: P1)

An administrator or receptionist needs to update customer information (Display Name, Email, Phone, or Document Number) when customer details change.

**Why this priority**: Maintaining accurate customer information is critical for communication and identifying customers. This is a core CRUD operation matching the employee management pattern.

**Independent Test**: Can be tested by selecting a customer, editing a field, saving, and verifying the change persists in the list.

**Acceptance Scenarios**:

1. **Given** a user with Admin or Receptionist role is viewing the customer list, **When** they click on a customer or click an "Edit" icon, **Then** an edit form opens with the customer's current information pre-filled.
2. **Given** the edit form is open, **When** the user modifies one or more fields and clicks Save, **Then** the customer record is updated and the list reflects the changes.
3. **Given** the edit form is open, **When** the user attempts to save with invalid data (e.g., malformed email), **Then** validation errors are shown and the save is prevented.
4. **Given** an edit is in progress, **When** the user clicks Cancel or closes the form without saving, **Then** no changes are persisted and the form closes.

---

### User Story 4 - Inactivate Customer (Priority: P2)

An administrator needs to inactivate a customer when that customer should no longer be available for new operations, while preserving historical records.

**Why this priority**: Inactivation is important for data hygiene but less frequent than create/read/update operations. Restricting lifecycle changes to Admin protects data integrity while preserving historical relationships.

**Independent Test**: Can be tested by selecting a customer, confirming inactivation, and verifying the customer no longer appears among active customers while historical records remain available.

**Acceptance Scenarios**:

1. **Given** a user with Admin role is viewing the customer list, **When** they choose to inactivate a customer, **Then** a confirmation dialog appears asking to confirm the inactivation.
2. **Given** the inactivation confirmation dialog is displayed for a customer with associated operations, **When** the administrator confirms inactivation, **Then** the customer no longer appears among available customers for new operations and remains linked to all existing pre-reservations, reservations, and rentals, which remain accessible in history.
3. **Given** the inactivation confirmation dialog is displayed, **When** the user cancels the inactivation, **Then** the dialog closes and the customer record remains unchanged.
4. **Given** a user with Receptionist role is viewing the customer list, **When** they look for inactivation options, **Then** no inactivation button or icon is visible on customer rows (permission check).
5. **Given** an administrator is viewing the customer list, **When** they choose to view inactive customers, **Then** inactive customers are shown separately and the administrator can reactivate a customer.
6. **Given** an inactive customer is reactivated by an administrator, **When** the customer list is shown, **Then** the customer appears among active customers and is available for new operations.

---

### User Story 5 - Sidebar Integration (Priority: P1)

The Clientes management interface should be accessible through a dedicated section in the application sidebar, consistent with the existing employees section.

**Why this priority**: Navigation integration is critical for user discoverability and consistent UX. Without this, users cannot access the customer management feature.

**Independent Test**: Can be tested by verifying the "Clientes" menu item appears in the sidebar and navigates to the customer management page.

**Acceptance Scenarios**:

1. **Given** a user with Admin or Receptionist role is logged in, **When** they view the application sidebar, **Then** a "Clientes" menu item is visible below or near the existing navigation items.
2. **Given** the Clientes menu item is visible, **When** the user clicks on it, **Then** the page navigates to the customer management interface.
3. **Given** the user is on the customer management page, **When** they view the sidebar, **Then** the Clientes item is highlighted/active to indicate the current section.

---

### Edge Cases

- Inactivated customers must remain visible in historical pre-reservations, reservations, and rentals, but unavailable for new operations. The active customer list is shown by default; administrators can view inactive customers separately and reactivate them.
- Active or inactive customer records must not share a display name, email, phone number, or document number.
- What happens if a user attempts to edit a customer that was inactivated by another user in the meantime? (Conflict: The system should show an error message)
- If a new or edited customer uses a display name, email, phone number, or document number assigned to any active or inactive customer, the change must be rejected and the conflicting field identified.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST display a paginated list of active customers by default with Display Name, Email, Phone, and Document Number visible in the Clientes admin interface.
- **FR-002**: System MUST search all customers in the selected status by Display Name, Email, Phone, or Document Number before applying pagination, so all matching results are discoverable across pages.
- **FR-003**: System MUST allow users with Admin or Receptionist roles to create new customers with Display Name, Email, Phone, and Document Number fields.
- **FR-004**: System MUST validate that all required fields (Display Name, Email, Phone, Document Number) are provided before creating a new customer.
- **FR-005**: System MUST validate email format during customer creation and edit operations.
- **FR-006**: System MUST allow users with Admin or Receptionist roles to edit customer information (Display Name, Email, Phone, Document Number).
- **FR-007**: System MUST allow only users with Admin role to inactivate customers; inactivation MUST preserve the customer's historical records and associations.
- **FR-008**: System MUST display a confirmation dialog before inactivating a customer.
- **FR-009**: System MUST prevent creating or updating a customer when any of its four fields (Display Name, Email, Phone, or Document Number) duplicates that field on any other active or inactive customer.
- **FR-010**: System MUST add a "Clientes" menu item to the application sidebar, matching the style and placement of existing menu items (e.g., "Empleados").
- **FR-011**: System MUST persist all customer data changes to the database and preserve inactivated customer records for historical reference.
- **FR-012**: System MUST display appropriate error messages when customer operations fail (validation errors, duplicate data, database errors).
- **FR-013**: System MUST automatically update the customer list after create/edit/inactivation/reactivation operations to reflect changes without requiring a page refresh.
- **FR-014**: System MUST support the existing customer selection workflow in Pre-Reservations (selecting existing customers and creating new ones on-the-fly).
- **FR-015**: System MUST show active customers by default and allow administrators to view inactive customers separately and reactivate them.

### Key Entities *(include if feature involves data)*

- **Customer**: Core entity representing a customer in the rental system
  - **Display Name** (string, required, unique): The name used to identify the customer in the UI
  - **Email** (string, required, unique): Customer's email address for communications
  - **Phone** (string, required, unique): Customer's phone number for contact
  - **Document Number** (string, required, unique): National ID or document number for identification
  - **Status** (active or inactive): Determines whether the customer appears for new operations; administrators can reactivate inactive customers.
  - **Created At** (timestamp, auto): Audit timestamp when customer record was created
  - **Updated At** (timestamp, auto): Audit timestamp when customer record was last modified

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Users can create a new customer by filling and submitting the form in under 1 minute from opening the Clientes section.
- **SC-002**: With 10,000 customer records, the 95th-percentile response time for customer search is under 1 second.
- **SC-003**: For a customer list containing matches and non-matches in each searchable field, searching returns all and only the matching customers in the selected status across all pages.
- **SC-004**: All customer data persists correctly across page refreshes and browser sessions (data integrity).
- **SC-005**: Customer list updates immediately after create/edit/inactivation/reactivation operations without manual page refresh.
- **SC-006**: Customer inactivation shows a confirmation dialog and preserves associated historical records.
- **SC-007**: Access control is enforced: Receptionist users cannot see inactivation options; only Admin users can inactivate customers.
- **SC-008**: Every submission missing a required field, containing an invalid email, or duplicating any customer field is rejected, and the affected field is identified to the user.
- **SC-009**: The Clientes section is accessible and visible in the sidebar for all authorized users (Admin and Receptionist roles).
- **SC-010**: Customer creation through the admin interface matches the workflow already used in Pre-Reservations (feature parity with existing flow).

## Assumptions

- **Existing Customer Data**: The customer entity and database already exist in the backend (confirmed: client package exists with controller, service, repository, entity, and DTO layers).
- **Pattern Consistency**: The customer management interface will follow the same UI/UX patterns and styling as the existing Employee management interface for consistency.
- **Role-Based Access**: The authentication and authorization system already supports role-based access control (Admin and Receptionist roles are already defined).
- **Audit Trails**: Customer mutations will use the existing audit-event mechanism to record the acting user, action, and customer identity; the customer record retains its createdAt and updatedAt timestamps.
- **API Layer**: The backend API already supports listing and creating customers; management operations will extend it using the existing Spring Boot controller → service → repository pattern.
- **Validation Rules**: Email, Phone, and Document Number must each be unique across active and inactive customers. Display Name is required but may be shared by distinct customers.
- **Frontend Framework**: Frontend will use Next.js, React, TypeScript, and Tailwind CSS (existing project stack).
- **Mobile Responsiveness**: The interface will be mobile-first and responsive, consistent with project constitution principles.
- **Search Performance**: Pagination and filtering are assumed to be implemented for performance with large customer datasets.
- **User Context**: Users accessing this feature are assumed to have stable internet connectivity and proper permissions assigned via the role system.
