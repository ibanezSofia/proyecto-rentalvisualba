# Dashboard Summary API

## `GET /api/v1/dashboard/summary`

Returns the current dashboard summary for the authenticated administrator.

### Authorization

- Requires an authenticated backoffice session.
- Requires role `ADMINISTRADOR`.
- No session: `401 Unauthorized`.
- Authenticated user with another role: `403 Forbidden`.

### Response: `200 OK`

```json
{
  "kpis": {
    "monthlyRevenue": 420000.00,
    "monthlyRevenueChangePercent": 12.5,
    "activeRentals": 3,
    "availableEquipment": 8,
    "totalEquipment": 12,
    "occupancyPercent": 33.3
  },
  "monthlyRevenue": [
    { "month": "2026-06", "label": "Jun", "amount": 110000.00 },
    { "month": "2026-07", "label": "Jul", "amount": 0.00 },
    { "month": "2026-08", "label": "Ago", "amount": 90000.00 },
    { "month": "2026-09", "label": "Sep", "amount": 0.00 },
    { "month": "2026-10", "label": "Oct", "amount": 160000.00 },
    { "month": "2026-11", "label": "Nov", "amount": 420000.00 }
  ],
  "equipmentActivity": [
    {
      "equipmentId": "00000000-0000-0000-0000-000000000101",
      "name": "Cámara demo",
      "operationCount": 4,
      "relativePercent": 100
    }
  ]
}
```

### Field semantics

- `monthlyRevenue` is the sum of non-cancelled rental totals attributed to their start month.
- `monthlyRevenueChangePercent` compares the current calendar month with the prior month. It is `0` when the prior month's revenue is zero.
- `activeRentals` counts rentals with status `ACTIVE`.
- `availableEquipment` counts equipment ready for rental: `IN_DEPOT` and `OPTIMAL`, excluding equipment tied to an active rental.
- `occupancyPercent` is active-rental equipment count divided by total equipment, expressed from 0 to 100. It is `0` if inventory is empty.
- `monthlyRevenue` array always contains six consecutive months, oldest first, including zeros.
- `equipmentActivity` contains up to five equipment ordered by operation count descending. `relativePercent` is the item's operation count divided by the top item's count, times 100.
- Monetary values are ARS decimal amounts; percentages are JSON numbers.

### Errors

- `401 Unauthorized`: absent or expired session.
- `403 Forbidden`: role is not `ADMINISTRADOR`.
- `5xx`: summary could not be calculated; the frontend displays an error and retry action rather than substituting mock data.
