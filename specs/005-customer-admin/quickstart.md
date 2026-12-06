# Quickstart: Customer Management

## Prerequisites

- PostgreSQL and the Spring Boot backend are configured using the project's existing environment.
- Frontend and backend dependencies are installed.
- A backoffice account with Administrador or Recepcionista role is available. To verify inactive-customer access, use an Administrador account and a separate Recepcionista account.
- Apply Flyway migrations only after checking/reconciling any pre-existing duplicate values identified by the migration preflight.

## Run focused tests

From `backend`:

```powershell
mvn -Dtest=ClientServiceTest test
mvn test
```

From `frontend`:

```powershell
pnpm test
pnpm build
```

Run the backend and frontend commands in their respective project directories. The focused service test should cover normalization, uniqueness checks for email, phone, and document number, duplicate display names, updates, status transitions, authorization, and audit events; frontend tests should cover the customer-management interactions and both navigation layouts.

## End-to-end scenarios

1. Sign in as Admin or Receptionist and open **Clientes** from desktop navigation and from the mobile topbar.
2. Verify active customers are listed with display name, email, phone, and document number. Search on each field and verify every matching record is discoverable across all pages, with non-matching records excluded; also verify pagination, empty, and loading states.
3. Create a customer with four unused values. Verify it appears in the active list and remains selectable in **Pre-reservas → Nueva pre-reserva**.
4. Attempt to create or edit a customer with each field duplicated by another customer, including an inactive one. Verify the operation is rejected with a conflict message identifying the field.
5. Edit each customer field and verify the updated values persist after reload. Cancel an edit and verify no changes persist.
6. As Admin, inactivate a customer and verify it is removed from the active list and pre-reservation choices but remains visible in historical pre-reservations/rentals.
7. As Admin, view inactive customers and reactivate one. Verify it returns to the active list and becomes selectable for new operations.
8. As Receptionist, verify there is no inactivation/reactivation control; attempt the corresponding API operations and verify the server rejects them with `403`.
9. Verify create, edit, inactivation, and reactivation activity is recorded by the existing audit-event mechanism with the acting user and customer identity.
10. Load a representative dataset of 10,000 customers, warm up the management search, then run repeated searches for each of the four fields across the active set. Record the 95th-percentile response time and verify it is under one second.

## API contract reference

See [contracts/clients-admin.md](./contracts/clients-admin.md) for request/response shapes, pagination, status behavior, authorization, and errors. See [data-model.md](./data-model.md) for lifecycle and data-integrity rules.
