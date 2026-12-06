# Customer Management API and UI Contracts

These contracts extend the existing `/api/v1/clients` resource. All endpoints require the existing authenticated backoffice session/token. Request and response bodies use JSON. JPA entities are never exposed directly.

## Authorization matrix

| Operation | Administrador | Recepcionista |
|---|---:|---:|
| List/search active customers | Allowed | Allowed |
| Create a customer | Allowed | Allowed |
| Edit active customer fields | Allowed | Allowed |
| View inactive-customer list | Allowed | Forbidden |
| Inactivate/reactivate a customer | Allowed | Forbidden |

Authorization is enforced by the backend; hiding controls in the frontend is supplementary only.

## Active customer selection

### `GET /api/v1/clients`

Keep the existing list response shape used by pre-reservations. Return active clients only so an inactive client cannot be selected for a new operation. Preserve the existing `ClientResponse` fields consumed by current callers.

**Success**: `200 OK`, array of active client responses.

### `POST /api/v1/clients`

Create a client using the existing endpoint and DTO contract. The administration form supplies exactly the four required fields.

```json
{
  "displayName": "Productora Ejemplo",
  "email": "contacto@example.com",
  "phone": "1155550000",
  "documentNumber": "30111222"
}
```

`notes` may remain optional for existing callers but is not shown or edited by the customer-management form. New clients start active.
Display names may be shared by distinct clients; email, phone, and document number must be unique across active and inactive clients.

**Success**: `201 Created`, existing client response.

## Administrative listing

### `GET /api/v1/clients/management`

Return a paginated, searchable client-management response. The default status is `ACTIVE`.

| Query | Type | Default / constraints |
|---|---|---|
| `page` | integer | `0` or greater; zero-based. |
| `size` | integer | `20`; maximum `100`. |
| `search` | string | Optional; matches display name, email, phone, or document number across all records in the selected status, before pagination is applied. |
| `status` | enum | `ACTIVE` by default; `INACTIVE` is Admin-only. |

**Success**: `200 OK`.

```json
{
  "items": [
    {
      "id": "00000000-0000-0000-0000-000000000000",
      "displayName": "Productora Ejemplo",
      "email": "contacto@example.com",
      "phone": "1155550000",
      "documentNumber": "30111222",
      "active": true,
      "createdAt": "2026-11-04T12:00:00Z",
      "updatedAt": "2026-11-04T12:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

The management response intentionally omits internal client-risk and notes fields.

## Edit customer

### `PATCH /api/v1/clients/{id}`

Allow Admin and Receptionist to update the four required fields of an active customer. Admin may also edit an inactive customer from the inactive-customer view; Receptionist updates targeting an inactive customer are forbidden. Validate required values, email format, and uniqueness against other clients, including inactive clients. Do not allow this endpoint to change lifecycle state, risk, or notes.

```json
{
  "displayName": "Productora Ejemplo",
  "email": "contacto@example.com",
  "phone": "1155550000",
  "documentNumber": "30111222"
}
```

**Success**: `200 OK`, updated management response.

## Inactivate or reactivate customer

### `PATCH /api/v1/clients/{id}/status`

Admin-only operation. Require an explicit confirmation in the UI before sending this request.

```json
{ "active": false }
```

To reactivate, set `active` to `true`. Do not physically delete a client or detach its historical relationships.

**Success**: `200 OK`, updated management response.

## Error behavior

| Status | Meaning |
|---|---|
| `400 Bad Request` | Missing required field or invalid email; return a clear field-level validation message where supported. |
| `401 Unauthorized` | No valid authenticated session/token. |
| `403 Forbidden` | Role is not allowed, such as a receptionist requesting inactive records or changing lifecycle state. |
| `404 Not Found` | Requested client does not exist. |
| `409 Conflict` | Email, phone, or document number conflicts with another client's value, including inactive records. Identify the conflicting field when possible. Duplicate display names are allowed. |

Existing authentication and error-response conventions remain authoritative.

## Frontend behavior contract

- Add `/admin/clientes` alongside `/admin/empleados`.
- Render a client list with search and pagination, and a create/edit form embedded in the page following the employee-management layout for Admin and Receptionist.
- Show active customers by default. Only Admin sees the inactive-customer filter and reactivation action.
- Only Admin sees the inactivation action; confirm before changing status.
- Render explicit loading, empty, error, success, and duplicate-field feedback.
- Use only Display Name, Email, Phone, and Document Number as create/edit form fields.
- Add Clientes to both desktop sidebar and mobile topbar, visible to Admin and Receptionist.
