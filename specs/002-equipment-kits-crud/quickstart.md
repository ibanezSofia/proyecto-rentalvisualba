# Quickstart de validación

## Prerrequisitos

- Java 17+, Maven 3.9+ y Node/pnpm instalados.
- PostgreSQL 17 disponible. La aplicación usa `DATABASE_URL`, `DATABASE_USERNAME` y `DATABASE_PASSWORD`; si no se definen, toma `jdbc:postgresql://localhost:5432/rental_visual_ba`, usuario `postgres` y password `postgres`.
- Un empleado administrador existente; para pruebas de permisos, una cuenta de rol no administrador.

## Ejecutar

1. Desde `backend/`, iniciar el servicio con `mvn spring-boot:run`.
2. Desde `frontend/`, instalar dependencias si es necesario con `pnpm install` y ejecutar `pnpm dev`.
3. Iniciar sesión en el backoffice y abrir Inventario.

Si el PostgreSQL local ya usa `5432`, se puede levantar una instancia temporal:

```powershell
docker run --name rvb-postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=rental_visual_ba -p 5434:5432 -d postgres:17
$env:DATABASE_URL='jdbc:postgresql://localhost:5434/rental_visual_ba'
$env:DATABASE_USERNAME='postgres'
$env:DATABASE_PASSWORD='postgres'
mvn spring-boot:run
```

## Escenarios de aceptación

1. Crear un equipo desde **Agregar Dispositivo** con precio `42000` y zona `Estante A1`. Confirmar que el código `EQ-...` es nuevo, los estados son `En Depósito` y `Óptimo`, y la zona no se escribe manualmente.
2. Editar el precio tres veces usando los controles rápidos y verificar variaciones exactas de `500`; escribir manualmente un importe válido que no sea múltiplo de `500` y tenga hasta dos decimales, confirmar que se acepta; probar más de dos decimales, un valor negativo y un valor inválido. Los rechazos de validación responden `400` con `code=VALIDATION_ERROR` y `details.fields`.
3. Consultar `GET /api/v1/inventory` combinando nombre/código, categoría, zona, ambos estados y disponibilidad; verificar paginación, cambio de tamaño de página y estado vacío. La opción de categorías debe incluir valores fuera de la primera página.
4. Crear un kit con dos equipos óptimos en depósito; confirmar disponibilidad. Cambiar un componente a taller y confirmar que el kit deja de estar disponible con una razón explicativa.
5. Intentar asignar `RENTED` desde el formulario y desde una solicitud directa; ambas operaciones deben rechazarse con `409` y `code=RENTED_STATUS_RESERVED`. Con un equipo ya alquilado, verificar que no se puede cambiar nombre, precio, zona, estado o composición; la API responde `409` con `code=EQUIPMENT_RENTED` aunque `locationStatus` esté desactualizado.
6. Como usuario con permiso de inventario, crear y editar un equipo o kit; como usuario sin ese permiso, confirmar que la API rechaza la operación con `403`.
7. Como administrador, crear una zona nueva y asignarla. Como otro rol, comprobar que la acción no aparece y que la API responde `403`.
8. Intentar eliminar una zona en uso y confirmar `409` con `code=LOCATION_ZONE_IN_USE` y `details.equipmentCodes`; eliminar una zona sin referencias y confirmar `204`.
9. Intentar eliminar un equipo incluido en un kit y confirmar `409` con `code=EQUIPMENT_IN_USE_BY_KIT` y `details.kitCodes`; eliminar un equipo independiente como administrador y confirmar `204`; repetir como no administrador y confirmar `403`.
10. Consultar auditoría y verificar actor, fecha/hora y acción para alta, edición de precio, cambio de estado, composición y eliminación.

Los conflictos de versión responden `409` con `code=OPTIMISTIC_VERSION_CONFLICT` y `details.expectedVersion`/`details.receivedVersion`; una zona inexistente o inactiva responde `409` con `code=INVALID_LOCATION_ZONE`.

## Validación automatizada

Desde `backend/`:

```powershell
mvn test
```

Para incluir las suites de integración PostgreSQL, definir los gates y la conexión:

```powershell
$env:DATABASE_URL='jdbc:postgresql://localhost:5434/rental_visual_ba'
$env:DATABASE_USERNAME='postgres'
$env:DATABASE_PASSWORD='postgres'
$env:INVENTORY_DB_INTEGRATION='true'
$env:RETURNS_DB_INTEGRATION='true'
$env:KIT_DB_INTEGRATION='true'
$env:DASHBOARD_DB_INTEGRATION='true'
mvn test
```

Desde `frontend/`:

```powershell
pnpm test
pnpm exec tsc --noEmit
pnpm build
```

## Correcciones específicas del entorno

- No existe `backend/mvnw`; usar el `mvn` instalado.
- En Windows/PowerShell se recomienda configurar la base con `DATABASE_*` en lugar de depender de valores por defecto, especialmente si `5432` está ocupado.
- Las pruebas que auditan usan el email del usuario autenticado. Al crear pruebas con `@WithMockUser`, el `username` debe coincidir con un registro de `employees`; de lo contrario la auditoría falla con `No se pudo identificar al usuario actuante`.
- El runtime local puede ser Java 26 aunque el proyecto compile con target 17.
- El contrato de error es `{ code, message, details, timestamp }`. El frontend actual sigue leyendo `message`/`detail`/`error`, por lo que tolera el campo adicional.

La matriz de endpoints, campos y errores está en [contracts/inventory-api.md](./contracts/inventory-api.md); entidades y transiciones están en [data-model.md](./data-model.md).
