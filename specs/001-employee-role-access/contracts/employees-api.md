# Employees API Contract

Base path: `/api/v1/employees`

Only `ADMINISTRADOR` may call these endpoints.

## GET `/`

Returns a paginated list of employees with `id`, `displayName`, `email`, `role`, `active`, `createdAt` and `updatedAt`. Password data is never included.

## POST `/`

Request:

```json
{
  "displayName": "Nombre Apellido",
  "email": "empleado@rentalvisualba.com",
  "role": "TECNICO",
  "temporaryPassword": "********"
}
```

Creates an active employee with one fixed role. Response `201` returns the safe employee DTO.

## PATCH `/{id}`

Allows an administrator to change `displayName`, `role` or `active`. Role values outside the three fixed roles are invalid.

## Authorization errors

- `401`: no valid session.
- `403`: authenticated employee is not an administrator.
- `409`: duplicate email or invalid state transition.

