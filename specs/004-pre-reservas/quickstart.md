# Quickstart: Pre-reservas persistentes

## Prerrequisitos

- PostgreSQL en `localhost:5433` con la base de desarrollo.
- Backend y frontend configurados como en el resto del proyecto.

## Validación backend

```powershell
cd backend
mvn test
```

Validar migraciones en una base limpia (sin reutilizar una base con V10 aplicada):

```powershell
docker exec rental-postgres psql -U rental -d postgres -c "DROP DATABASE IF EXISTS pre_reservas_check;"
docker exec rental-postgres psql -U rental -d postgres -c "CREATE DATABASE pre_reservas_check;"
docker exec rental-postgres psql -U rental -d pre_reservas_check -f /dev/stdin < src/main/resources/db/migration/V1__employee_auth_baseline.sql
# repetir V2..V10 o ejecutar la aplicación con la base nueva
```

Comprobar:

```sql
SELECT COUNT(*) FROM pre_reservations;
SELECT COUNT(*) FROM pre_reservation_items;
SELECT conname FROM pg_constraint WHERE conrelid = 'pre_reservations'::regclass;
```

## Validación frontend

```powershell
cd frontend
pnpm test
pnpm build
```

## Escenario manual

1. Iniciar sesión como recepcionista y consultar `POST /api/v1/availability/check` con un equipo y un rango disponible; confirmar que devuelve `available: true`.
2. Repetir la consulta con un equipo alquilado en una fecha límite del rango; confirmar que el solapamiento inclusivo lo marca no disponible.
3. Consultar un kit con un componente en taller o con una pre-reserva no rechazada solapada; confirmar que el kit devuelve ese componente como impedimento.
4. Consultar con fechas invertidas, IDs inexistentes y artículos repetidos; confirmar los errores `400`/`404`.
5. Abrir el catálogo público y comprobar que los equipos y precios coinciden con el inventario del backend.
6. Elegir un equipo disponible y un rango de fechas, completar nombre, email, teléfono y documento, y enviar la solicitud.
7. Confirmar el mensaje de éxito solo después de recibir respuesta del backend.
8. Iniciar sesión como recepcionista y abrir `/admin/pre-reservas`.
9. Confirmar que la solicitud pública aparece asociada al cliente y al equipo seleccionado.
10. Recargar la página y confirmar que la solicitud sigue visible.
11. Intentar enviar una solicitud con un email existente y datos de identidad distintos; verificar el rechazo y que no se crea otra pre-reserva.
12. Intentar enviar una solicitud con fechas que se solapan con un alquiler activo o una pre-reserva no rechazada; verificar el error de disponibilidad.
13. Autorizar una pre-reserva sin conflicto y confirmar el estado `AUTORIZADA`.
