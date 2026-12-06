# Quickstart de validación

## Prerequisites

- PostgreSQL disponible con una base de pruebas.
- Backend Spring Boot iniciado con la configuración de pruebas.
- Frontend iniciado desde `frontend/`.
- Tres empleados de prueba creados por un administrador: uno por rol.
- Un dispositivo con devolución pendiente para las pruebas del técnico.

## Backend

Desde `backend/`, ejecutar la suite de pruebas:

```text
mvn test
```

`backend/` no incluye Maven Wrapper; usar `mvn` (validado con Maven 3.9.11 y Java 26).

Las pruebas de integración con PostgreSQL se omiten por defecto. Para ejecutarlas, primero iniciar una base temporal:

```text
docker run -d --name rvb-postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=rental_visual_ba -p 5434:5432 postgres:17-alpine
```

Luego exportar los gates y la conexión antes de `mvn test`:

```text
INVENTORY_DB_INTEGRATION=true
RETURNS_DB_INTEGRATION=true
KIT_DB_INTEGRATION=true
DASHBOARD_DB_INTEGRATION=true
DATABASE_URL=jdbc:postgresql://localhost:5434/rental_visual_ba
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=postgres
```

En PowerShell, exportarlas con `$env:NOMBRE='valor'` antes de `mvn test`.

Validar al menos:

1. Login correcto de los tres roles y rechazo uniforme de credenciales inválidas.
2. Sesión rechazada después de logout, expiración, revocación o desactivación del empleado.
3. Administrador puede listar/crear/activar/desactivar empleados y cambiar entre los tres roles fijos.
4. Recepcionista recibe `403` al eliminar dispositivos, modificar `location`, acceder a empleados o consultar finanzas.
5. Técnico recibe `403` fuera de equipos asignados y `Registrar devolución`.
6. Check-in válido con tres afirmativas produce `EN_DEPOSITO` + `OPTIMO`.
7. Check-in con una negativa produce `EN_TALLER` + `EN_REVISION_TECNICA` y acepta observaciones.
8. Checklist incompleto, devolución repetida y devolución inexistente no mutan el dispositivo.
9. Cada mutación sensible crea un `AuditEvent` con actor y fecha.

Los cuerpos y códigos esperados están en [auth-api.md](./contracts/auth-api.md), [employees-api.md](./contracts/employees-api.md) y [returns-api.md](./contracts/returns-api.md).

## Frontend

Desde `frontend/`, instalar dependencias y ejecutar las verificaciones:

```text
pnpm install
pnpm test
pnpm exec tsc --noEmit
pnpm build
```

Con el backend disponible:

1. Abrir `/admin/login` y comprobar que solo existe el flujo de ingreso, sin pestaña de crear usuario.
2. Iniciar sesión con cada rol y confirmar que la navegación coincide con la matriz de [data-model.md](./data-model.md).
3. Intentar abrir una URL restringida directamente y verificar la pantalla de acceso denegado sin datos parciales.
4. Confirmar estados de carga, error, sesión expirada y logout.
5. Ejecutar `Registrar devolución` como técnico y comprobar los dos resultados de estado.
6. Confirmar que el alta de nuevos alquileres no está disponible y que recepción solo consulta alquileres existentes.
