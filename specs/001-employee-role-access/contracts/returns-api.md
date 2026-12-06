# Returns API Contract

Base path: `/api/v1/returns`

## GET `/assigned`

Only `TECNICO` may call this endpoint. Returns active rented devices with the pending return identifier and the minimum data needed for check-in, including the current zone as a storage suggestion. No customer, employee or financial data is included.

## GET `/equipment/{equipmentId}/calendar`

Only `TECNICO` may call this endpoint. Returns the equipment's due date, received check-ins and not-received attempts, ordered newest first.

## POST `/{returnId}/check-in`

Only `TECNICO` may call this endpoint.

Request:

```json
{
  "received": true,
  "functioning": true,
  "accessoriesComplete": true,
  "newPhysicalDamage": false,
  "destinationStatus": "IN_DEPOT",
  "technicalStatus": "OPTIMAL",
  "locationZoneId": "<active-zone-uuid>",
  "observations": ""
}
```

Rules:

- `received` is required. When false, checklist/destination fields are omitted; the attempt is recorded, the equipment remains rented, and the rental stays active.
- When true, all checklist booleans, `destinationStatus`, and `technicalStatus` are required.
- `IN_DEPOT` requires a fully positive checklist, `OPTIMAL`, and an active `locationZoneId`; the selected zone becomes the equipment's current zone.
- `IN_WORKSHOP` requires an observation explaining the reason and a non-`OPTIMAL` technical status.
- A negative checklist cannot be returned to the depot.
- The rental item must be pending and may be received only once. Not-received attempts do not consume that pending item.
- A rental completes only after all of its items have been received; its equipment transitions, check-in record and audit event are one transaction.

Errors: `400` invalid checklist, `404` unknown return, `409` already completed/no pending return, `403` wrong role.
