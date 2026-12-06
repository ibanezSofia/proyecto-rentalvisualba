# Inventory API Contract

Base path: `/api/v1`

All request bodies use JSON. All responses are DTOs; JPA entities are never exposed. Validation failures return the existing error envelope extended with field errors. Domain conflicts return an explicit conflict message/code and relevant IDs.

## Combined inventory

`GET /inventory`

Query parameters: `page` (base 0), `size` (default 10, max 100), `sort` (`name`, `code`, `dailyPrice` with direction), `q`, `category`, `itemType` (`EQUIPMENT`/`KIT`), `locationStatus` (`IN_DEPOT`/`RENTED`/`IN_WORKSHOP`), `technicalStatus` (`OPTIMAL`/`IN_REPAIR`/`UNDER_TECHNICAL_REVIEW`), `locationZoneId`, `available`, `combinedState`, `minPrice`, and `maxPrice`.

Response: `{ "items": [...], "page": { "number", "size", "totalElements", "totalPages" } }`.

## Equipment

- `GET /equipment/{id}` -> equipment DTO
- `POST /equipment` -> `201` equipment DTO. Request: `name`, `category`, `dailyPrice`, `locationZoneId`; server generates code and initial states.
- `PUT /equipment/{id}` -> updated equipment DTO. Request includes only mutable fields and `version`.
- `DELETE /equipment/{id}` -> `204` or conflict if rented/committed/in a kit; only `ADMINISTRADOR`

Equipment DTO includes `id`, `equipmentCode`, fields above, enum codes plus exact Spanish labels, `editable`, `version`, and audit timestamps.

## Kits

- `GET /kits/{id}` -> kit DTO with component summaries and derived availability
- `POST /kits` -> `201` kit DTO. Request: `name`, `dailyPrice`, `componentEquipmentIds[]`.
- `PUT /kits/{id}` -> updated kit DTO with allowlisted mutable fields and `version`
- `DELETE /kits/{id}` -> `204` or conflict while rented/committed; only `ADMINISTRADOR`

## Location zones

- `GET /locations` -> active zones
- `POST /locations` -> `201`, `ADMINISTRADOR` only; request `{ "name": "Estante A1" }`
- `DELETE /locations/{id}` -> `204` only when unreferenced; otherwise `409` with affected equipment codes

## Authorization and error behavior

- Inventory reads require an authenticated role allowed by the existing backoffice policy.
- Equipment/kit writes require the existing inventory mutation permission.
- Equipment/kit creation and updates require the inventory mutation permission; deletion requires `ADMINISTRADOR`.
- Location creation/deletion requires `ADMINISTRADOR`.
- Deleting equipment referenced by one or more kits returns `409` with the affected kit IDs/codes.
- Mutating an item with `RENTED` state returns `409` with a stable conflict code.
- Optimistic version mismatch returns `409`.

## Price validation

`dailyPrice` accepts any numeric value from `0` through `9999999999.99`, with at most two decimal places. Values with more than two decimal places are rejected; the API does not round silently. Quick controls change it by exactly `500`; manual entry is not restricted to multiples of `500`.

## QR scope

Equipment and kit codes are returned as stable identifiers only. QR label generation, printing, camera scanning and scan-triggered operational flows are explicitly outside this contract and must be introduced by a separate feature.
