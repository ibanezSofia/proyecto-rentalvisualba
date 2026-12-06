# Data Model: Rentals Dashboard

## Rental

Represents one customer rental.

| Field | Type | Constraints |
|---|---|---|
| `id` | UUID | Primary key |
| `client_id` | UUID | Required FK to `clients.id` |
| `status` | VARCHAR | Required; `ACTIVE`, `COMPLETED`, or `CANCELLED` |
| `start_date` | DATE | Required |
| `end_date` | DATE | Required; not earlier than `start_date` |
| `total_amount` | NUMERIC(12,2) | Required, non-negative |
| `created_at` | TIMESTAMPTZ | Required |
| `updated_at` | TIMESTAMPTZ | Required |

One rental has one or more items. An `ACTIVE` rental contributes to active rental count and current occupancy. `COMPLETED` represents historical activity. `CANCELLED` contributes neither revenue nor occupancy.

## Rental Item

Represents one physical equipment item rented as part of a rental.

| Field | Type | Constraints |
|---|---|---|
| `id` | UUID | Primary key |
| `rental_id` | UUID | Required FK to `rentals.id`, cascade delete |
| `equipment_id` | UUID | Required FK to `equipment.id` |
| `daily_price` | NUMERIC(12,2) | Required, non-negative snapshot of the agreed daily rate |
| `created_at` | TIMESTAMPTZ | Required |
| `updated_at` | TIMESTAMPTZ | Required |

Each row relates one equipment item to a rental. Historical operation counts group by equipment. The price snapshot preserves the rate used even if inventory pricing changes.

## Dashboard Summary DTO

The read-only response contains:

- **KPIs**: income for the current calendar month, percentage change against the previous month, active rental count, available equipment count, total equipment count, and current occupancy percentage.
- **Monthly income series**: six consecutive calendar months, oldest first, each with a stable month key, display label, and amount.
- **Equipment activity series**: up to five equipment records ordered by historical rental-item count descending, with equipment ID/name, operation count, and relative percentage against the most-used item.

No client contact data, document number, notes, or persistence entities are included.

## Data Rules

- Availability counts only equipment in `IN_DEPOT` and `OPTIMAL`; active rental relationships are considered when ensuring occupied equipment is not reported as available.
- Active rentals are those with status `ACTIVE`, independent of whether the scheduled end date has passed; check-in/closure is outside this feature.
- Monthly income is attributed to the start month of non-cancelled rentals. The current month and preceding month are based on the server's current date.
- The six-month series includes months with no rental activity using zero values.
- A month-over-month change is zero when the previous month has no revenue.
- Empty data sets return zero KPIs and empty equipment activity; the month series remains complete.
- Demo inserts are keyed by fixed UUIDs and use conflict-safe inserts. Support customer/equipment rows are inserted only when their fixed IDs do not already exist.
