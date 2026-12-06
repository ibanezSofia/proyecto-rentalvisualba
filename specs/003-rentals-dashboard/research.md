# Research: Rentals Dashboard

## Decisions

### Modelo de datos y migración

- **Decision**: Crear `rentals` y `rental_items` con IDs UUID, FK a `clients` y `equipment`, estados `ACTIVE`, `COMPLETED` y `CANCELLED`, fechas, total monetario y precio diario aplicado por ítem. La migración usará identificadores demo estables y agregará solo los registros de soporte que falten para clientes/equipos demo.
- **Rationale**: Los esquemas existentes no contienen alquileres y las migraciones V2/V3 crean tablas, pero no un juego de demo completo de clientes y equipos. Las relaciones estables permiten instalar la app desde cero y repetir migraciones sin duplicados ni sobrescribir datos reales.
- **Alternatives considered**: Insertar alquileres con IDs autogenerados o depender de filas existentes; ambas opciones hacen que una instalación limpia no tenga una carga demo verificable y dificultan la idempotencia.

### Agregaciones de dashboard

- **Decision**: Calcular los KPIs desde el repositorio de alquileres e inventario; agregar ingresos al mes calendario de inicio del alquiler; construir una serie cronológica de seis meses con ceros; calcular ocupación actual sobre inventario persistido y clasificar equipos por conteo histórico de ítems.
- **Rationale**: Conserva el significado visible de los componentes actuales (`metricas.ts`) y usa reglas deterministas reproducibles en consultas independientes. La fuente de verdad será PostgreSQL, no las listas mock del frontend.
- **Alternatives considered**: Mantener cálculos/client-side o asignar cada alquiler a cada mes calendario que atraviesa; lo primero mantiene valores estáticos y lo segundo cambia el significado de ingresos sin estar definido en la UI actual.

### Seguridad

- **Decision**: Usar `@PreAuthorize("hasRole('ADMINISTRADOR')")` en el controlador del resumen, además de autenticación de sesión existente.
- **Rationale**: `SecurityConfig` requiere sesión para las rutas protegidas y el proyecto ya habilita seguridad por método. La constitución restringe finanzas y visión global al administrador.
- **Alternatives considered**: Solo restringir la ruta del frontend; no protege el endpoint de acceso directo.

### Frontend y errores

- **Decision**: Implementar un cliente de API con tipos explícitos y cargar el resumen en componente cliente; mostrar carga, error con reintento y resultado real, manteniendo presentación de KPI y gráficos.
- **Rationale**: Las tarjetas actuales son componentes síncronos que consumen `lib/metricas.ts` y no manejan errores; el servicio y el patrón fetch deben seguir `frontend/lib` y los componentes existentes.
- **Alternatives considered**: Renderizar datos de fallback local ante errores; produce estado engañoso, por lo que la interfaz comunicará el error en lugar de simular éxito.

## Integration Notes

- Flyway aplica migraciones numeradas tras las versiones V1-V4.
- Los IDs de demo serán constantes para no modificar relaciones en una segunda ejecución.
- Se probará seguridad con los roles ya definidos: `ADMINISTRADOR`, `RECEPCIONISTA`, `TECNICO`, y falta de autenticación.
- Validación real usará Postgres de Docker Compose cuando la instancia del entorno pueda levantarse; pruebas de repositorio/endpoint seguirán la infraestructura Maven existente.
