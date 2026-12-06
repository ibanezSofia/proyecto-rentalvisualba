# Contrato: Pre-reservas API

Base: `/api/v1/pre-reservations`

Roles permitidos: `ADMINISTRADOR`, `RECEPCIONISTA`.

## POST `/api/v1/availability/check`

Consulta la disponibilidad de equipos y kits para un rango inclusivo de fechas. Requiere sesión de `ADMINISTRADOR` o `RECEPCIONISTA`.

```json
{
  "startDate": "2026-11-10",
  "endDate": "2026-11-12",
  "items": [
    { "itemType": "EQUIPMENT", "itemId": "uuid" },
    { "itemType": "KIT", "itemId": "uuid" }
  ]
}
```

La respuesta mantiene el orden solicitado y reporta `available` y los componentes que impiden usar cada artículo. Se considera no disponible un equipo fuera de `IN_DEPOT` o `OPTIMAL`, con un alquiler `ACTIVE` solapado, o incluido en una pre-reserva no `RECHAZADA` solapada. Un kit está disponible solo si tiene componentes y todos cumplen esas reglas.

- `200`: consulta completada.
- `400`: rango invertido, lista vacía o artículo duplicado.
- `404`: equipo o kit inexistente.

## GET `/api/v1/public/equipment`

No requiere sesión. Devuelve los equipos del inventario que alimentan el catálogo público.

```json
[
  {
    "id": "uuid",
    "code": "EQ-001",
    "name": "Sony Alpha A7 III",
    "category": "Cámaras",
    "dailyPrice": 35000.00,
    "locationZoneName": "Estante A1",
    "locationStatus": "IN_DEPOT",
    "technicalStatus": "OPTIMAL"
  }
]
```

El catálogo usa `id` como `equipmentId` al enviar una solicitud.

## GET `/api/v1/pre-reservations`

Devuelve todas las pre-reservas ordenadas por creación descendente.

```json
[
  {
    "id": "uuid",
    "clientId": "uuid",
    "clientName": "Productora Sur Cine",
    "contact": "malena@surcine.com",
    "startDate": "2026-11-10",
    "endDate": "2026-11-12",
    "totalAmount": 365000.00,
    "status": "PENDIENTE",
    "availability": "OK",
    "equipment": [
      { "id": "uuid", "code": "EQ-001", "name": "Sony FX6 Full Frame" }
    ],
    "createdAt": "2026-11-03T10:00:00Z",
    "updatedAt": "2026-11-03T10:00:00Z"
  }
]
```

## POST `/api/v1/pre-reservations`

```json
{
  "clientId": "uuid",
  "startDate": "2026-11-10",
  "endDate": "2026-11-12",
  "totalAmount": 365000.00,
  "equipmentIds": ["uuid", "uuid"]
}
```

Responde `201` con el mismo formato del listado.

Errores:

- `400`: fechas inválidas, sin equipos o IDs duplicados.
- `404`: cliente o equipo inexistente.
- `409`: no aplica en alta; los conflictos se informan como `availability: "CONFLICTO"`.

## PUT `/api/v1/pre-reservations/{id}`

Mismo cuerpo que el alta. Conserva el estado actual. Responde `200`.

## PATCH `/api/v1/pre-reservations/{id}/decision`

```json
{ "status": "AUTORIZADA" }
```

Valores permitidos: `AUTORIZADA`, `RECHAZADA`.

- `200`: decisión aplicada.
- `400`: estado no permitido.
- `409`: se intenta autorizar una pre-reserva con `availability: "CONFLICTO"`.

## POST `/api/v1/customer/pre-reservations`

Requiere una sesión activa de cliente y token CSRF. El cliente se obtiene de la sesión; el cuerpo no acepta datos de identidad.

```json
{
  "startDate": "2026-11-10",
  "endDate": "2026-11-12",
  "equipmentIds": ["uuid"]
}
```

El servidor calcula el importe con los precios vigentes y persiste la solicitud como `PENDIENTE`, vinculada al cliente autenticado.

- `201`: solicitud recibida.
- `400`: datos inválidos, fechas invertidas o sin equipos.
- `401`: falta la sesión de cliente.
- `404`: algún equipo no existe.
- `409`: equipos no disponibles para esas fechas.

## Auditoría

- `PRE_RESERVATION_CREATED`
- `PRE_RESERVATION_UPDATED`
- `PRE_RESERVATION_AUTHORIZED`
- `PRE_RESERVATION_REJECTED`
- El portal requiere cuenta de cliente antes de iniciar una solicitud; el endpoint público de creación anónima fue retirado.
