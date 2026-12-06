# Data Model: Customer Management

## Client

The existing `Client` entity remains the single source of truth for individual and business customers. Existing identifiers and references from pre-reservations/rentals remain unchanged.

| Field | Type / behavior | Rules |
|---|---|---|
| `id` | UUID | Existing stable identity; never replaced during update or inactivation. |
| `displayName` | String | Required; trim surrounding whitespace; may be shared by multiple clients. |
| `email` | String | Required; trim and lowercase; valid email format; unique across active and inactive clients. |
| `phone` | String | Required; trim surrounding whitespace; unique across active and inactive clients. |
| `documentNumber` | String | Required; trim surrounding whitespace; unique across active and inactive clients. |
| `active` | Boolean | Defaults to `true`; only administrators can change lifecycle state. |
| `risk` | Existing enum | Preserve current value and handling; not editable by this feature. |
| `notes` | Existing nullable text | Preserve current value and handling; not editable by this feature. |
| `createdAt` | Instant | Existing creation timestamp; unchanged by updates and lifecycle transitions. |
| `updatedAt` | Instant | Existing update timestamp; advances after updates and lifecycle transitions. |

### Relationships

- One client can be associated with multiple pre-reservations and rentals.
- Inactivation does not delete the client row or alter any existing relationship.
- Historical operations continue to resolve their client even after the client becomes inactive.
- New pre-reservations and other new operations only offer active clients.

### Validation and integrity

- Every client must have all four management fields.
- Email, phone, and document number must each be unique across the full client table, including inactive clients. Display names are not unique.
- Email is normalized to lowercase and text fields are trimmed before duplicate checks and persistence, consistent with current client creation.
- Database uniqueness constraints are authoritative; service-level checks provide a field-specific conflict response, including when concurrent requests race.
- Before applying new uniqueness constraints to an existing deployment, detect conflicting rows and resolve them explicitly. Do not merge clients, rewrite values, or remove data automatically.
- Inactivation and reactivation preserve identity and associations. Reactivation may be rejected if the record conflicts with a uniqueness rule only if such conflicts exist from pre-migration legacy data; normal post-migration records cannot create that conflict.
- Customer mutations are recorded via existing audit events, not new `createdBy`/`updatedBy` entity columns.

## Lifecycle

```text
ACTIVE -- administrator inactivates --> INACTIVE
INACTIVE -- administrator reactivates --> ACTIVE
```

- Admin and Receptionist can read active customers, create customers, and edit active customer fields. Admin can also view and edit inactive customers.
- Only Admin can access inactive customer listings and perform either lifecycle transition.
- Inactive clients remain available to history views but are excluded from new-operation selection.
