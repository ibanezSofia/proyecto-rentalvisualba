# Auth API Contract

Base path: `/api/v1/auth`

## POST `/login`

Request:

```json
{
  "email": "empleado@rentalvisualba.com",
  "password": "********"
}
```

Response `200`:

```json
{
  "employee": {
    "id": "uuid",
    "displayName": "Nombre",
    "email": "empleado@rentalvisualba.com",
    "role": "RECEPCIONISTA"
  },
  "expiresAt": "2026-10-19T20:00:00Z"
}
```

The access token is delivered only through a secure HttpOnly cookie. The response never contains a password or password hash.

Errors: `401` for invalid credentials or inactive employee; message must not reveal whether the email exists.

## POST `/logout`

Invalidates the current session and clears the secure cookie. Response `204`.

## GET `/me`

Returns the authenticated employee profile and role. Response `401` when the session is missing, expired, revoked, or the employee is inactive.

## Authorization

All non-public routes require an authenticated active employee. The backend must enforce role permissions independently of frontend visibility.
