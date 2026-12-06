# Feature Specification: Rentals Dashboard

**Feature Branch**: `003-rentals-dashboard`

**Created**: 2026-11-01

**Status**: Draft

**Input**: User description: "Implementar la migración rentals + rental_items. Cargar los alquileres activos e históricos demo en Postgres. Crear el módulo backend de alquileres y GET /api/v1/dashboard/summary. Reemplazar el Resumen estático por componentes que consuman ese endpoint, con estados de carga/error. Verificar KPIs, gráficos y permisos contra la DB real."

## User Scenarios & Testing

### User Story 1 - Consultar un resumen real del negocio (Priority: P1)

Como administrador, quiero consultar los indicadores del negocio calculados a partir de alquileres e inventario persistidos para tomar decisiones con información actualizada.

**Why this priority**: El objetivo principal es reemplazar métricas de ejemplo por resultados verificables de la base de datos real.

**Independent Test**: Con registros conocidos de alquileres e inventario, un administrador consulta el resumen y verifica que cada indicador y serie coincide con esos registros.

**Acceptance Scenarios**:

1. **Given** alquileres activos e históricos y equipos persistidos, **When** un administrador abre Resumen, **Then** ve ingresos, alquileres activos, equipos disponibles, ocupación e indicadores históricos calculados desde esos datos.
2. **Given** no existen alquileres para el período consultado, **When** el administrador abre Resumen, **Then** las cifras y las series muestran valores vacíos o cero sin errores ni datos ficticios.
3. **Given** el endpoint no responde correctamente, **When** el administrador abre Resumen, **Then** ve un estado de error explícito y una opción para volver a intentar.

### User Story 2 - Revisar alquileres activos e históricos de demostración (Priority: P2)

Como administrador, quiero contar con alquileres activos e históricos de demostración vinculados a clientes y equipos existentes para validar el modelo y los indicadores de punta a punta.

**Why this priority**: Los registros de demostración permiten validar cálculos, relaciones y escenarios de uso desde una base recién inicializada.

**Independent Test**: Se aplican las migraciones a una base PostgreSQL vacía y se comprueba que los alquileres demo estén relacionados con clientes y equipos válidos y cubran estados activos e históricos.

**Acceptance Scenarios**:

1. **Given** las migraciones existentes aplicadas, **When** se aplica la migración de alquileres, **Then** se crean las estructuras de alquiler y sus ítems con relaciones e integridad válidas.
2. **Given** una instalación limpia, **When** finalizan las migraciones, **Then** existen datos demo activos e históricos que permiten verificar los indicadores.
3. **Given** las migraciones se ejecutan más de una vez o encuentran datos previos, **When** se cargan los datos demo, **Then** no se duplican registros ni se alteran datos de negocio existentes.

### User Story 3 - Restringir el resumen a usuarios autorizados (Priority: P1)

Como organización, quiero que solo los administradores puedan ver los indicadores financieros y globales para proteger la información del negocio según los roles existentes.

**Why this priority**: El resumen contiene datos financieros y la constitución del proyecto restringe la visión global y financiera al administrador.

**Independent Test**: Se solicita el resumen sin sesión, con sesión de recepción, con sesión técnica y con sesión de administrador; se comprueba que solo el último obtiene los datos.

**Acceptance Scenarios**:

1. **Given** un usuario no autenticado, **When** solicita el resumen, **Then** recibe una respuesta no autorizada y ningún dato del dashboard.
2. **Given** un usuario autenticado sin rol administrador, **When** solicita el resumen, **Then** recibe una respuesta prohibida y ningún dato del dashboard.
3. **Given** un administrador autenticado, **When** solicita el resumen, **Then** recibe los KPIs y series correspondientes a los datos persistidos.

### Edge Cases

- La base no contiene clientes, equipos o alquileres; las consultas deben devolver colecciones vacías e indicadores cero de forma consistente.
- Hay alquileres históricos sin actividad en alguno de los últimos seis meses; la serie debe incluir esos meses con cero.
- Los equipos o clientes relacionados con alquileres no deben exponerse como entidades persistentes; las respuestas deben contener únicamente datos de resumen necesarios.
- El endpoint falla o la sesión expira durante la carga; la pantalla debe comunicar el error y permitir reintentar sin mostrar valores estáticos como si fueran reales.
- Los permisos se deben aplicar en el backend además de ocultar o proteger visualmente la pantalla.

## Requirements

### Functional Requirements

- **FR-001**: El sistema MUST conservar cada alquiler con su cliente, rango de fechas, estado, importe y marcas temporales.
- **FR-002**: El sistema MUST conservar los equipos asociados a cada alquiler como ítems individuales, junto con los importes necesarios para calcular ingresos históricos.
- **FR-003**: El sistema MUST impedir relaciones inválidas entre alquileres, clientes y equipos mediante integridad de datos.
- **FR-004**: Una instalación nueva MUST incluir alquileres de demostración activos e históricos vinculados a clientes y equipos disponibles en esa instalación.
- **FR-005**: La carga demo MUST ser segura ante reejecución y MUST NOT borrar ni sobrescribir información de negocio existente.
- **FR-006**: El sistema MUST ofrecer un resumen con ingresos del mes y variación mensual, alquileres activos, equipos disponibles, ocupación y series para los gráficos existentes.
- **FR-007**: Los indicadores MUST calcularse desde alquileres e inventario persistidos; MUST NOT presentar las métricas estáticas de ejemplo como información real.
- **FR-008**: Las series mensuales MUST incluir los últimos seis meses en orden cronológico y representar con cero los meses sin ingresos.
- **FR-009**: Solo los usuarios con rol Administrador MUST poder acceder al resumen; otros roles autenticados y usuarios sin autenticar MUST recibir respuestas acordes a sus permisos.
- **FR-010**: La pantalla Resumen MUST presentar estados explícitos de carga y error y permitir reintentar una consulta fallida.
- **FR-011**: La pantalla MUST conservar las tarjetas y gráficos existentes, alimentándolos con la respuesta tipada del resumen.
- **FR-012**: El backend MUST exponer contratos de respuesta que no filtren entidades internas ni campos personales innecesarios.

### Key Entities

- **Alquiler**: Operación de alquiler asociada a un cliente, con estado, período, importe y marcas temporales.
- **Ítem de alquiler**: Equipo físico incluido en un alquiler, con precio aplicado que permite conservar el valor de la operación.
- **Cliente**: Persona u organización ya registrada que contrata un alquiler.
- **Equipo**: Unidad de inventario existente que se alquila y participa en indicadores de disponibilidad y ocupación.
- **Resumen del dashboard**: Conjunto calculado de indicadores y series agregadas para el administrador.

## Success Criteria

### Measurable Outcomes

- **SC-001**: En una base con registros demo, el 100% de los valores del resumen coincide con cálculos independientes sobre los registros almacenados.
- **SC-002**: Los gráficos muestran seis períodos mensuales consecutivos, en orden, con cero para períodos sin ingresos.
- **SC-003**: El resumen devuelve datos únicamente a administradores; solicitudes de los demás roles y sin sesión no incluyen información del dashboard.
- **SC-004**: Ante carga o fallo de red, la interfaz siempre muestra el estado correspondiente y no presenta datos demo estáticos como valores confirmados.
- **SC-005**: Una instalación limpia contiene al menos un alquiler activo y uno histórico, sin registros duplicados tras reiniciar la aplicación.

## Assumptions

- El módulo de alquileres cubre persistencia y consulta requerida por el dashboard; las operaciones de alta, edición, entrega y devolución quedan fuera de este alcance.
- Se reutilizan el esquema de clientes, equipos, sesiones y roles existentes.
- Un alquiler se considera activo cuando su estado persistido indica que está en curso; el importe mensual se atribuye al mes de inicio del alquiler para mantener una regla estable y verificable.
- La ocupación se calcula como porcentaje del inventario alquilado en el período actual; el gráfico por equipo utiliza actividad histórica registrada.
- Los datos demo se inicializan mediante la migración y el acceso al endpoint requiere una sesión de backoffice válida.
