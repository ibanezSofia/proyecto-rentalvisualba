# Feature Specification: Login y permisos de empleados

**Feature Branch**: `001-employee-role-access`

**Created**: 2026-10-19

**Status**: Draft

**Input**: User description: "necesitamos crear el login de la empresa, cada empleado tendria su rol, y sus permisos. el administrador deberá poder hacer todo lo que quiera en el sistema. el recepcionista, deberá poder hacer lo que quiera, menos eliminar un dispositivo, y crear nuevos lugares fisicos en el sistema llamado `location` y obviamente, no tener acceso a la informacion financiera. podra registrar un alquiler mas adelante. el tecnico tendra su apartado `Registrar devolución`, lo que vendria a ser el check in."

## Clarifications

### Session 2026-10-19

- Q: ¿Qué acciones operativas concretas debe poder realizar el recepcionista, además de consultar inventario y gestionar entregas/devoluciones, sin acceder a finanzas, eliminar dispositivos ni crear `location`? → A: Clientes, reservas/pre-reservas, alquileres, entregas y devoluciones; consultar y actualizar datos operativos, sin eliminar dispositivos, crear/modificar `location`, administrar empleados/permisos ni ver finanzas.
- Q: ¿Qué puede y qué no puede hacer el técnico fuera de `Registrar devolución`? → A: Solo registrar devoluciones y ver los equipos asignados; no puede consultar reservas ni modificar ningún dato adicional.
- Q: ¿El administrador debe poder asignar únicamente los tres roles fijos o también crear permisos personalizados por empleado? → A: Solo tres roles fijos; el administrador asigna o cambia el rol completo, sin excepciones individuales.
- Q: ¿Cómo deben crearse las cuentas de empleados: cualquier persona puede registrarse desde `login-form.tsx` o solo un administrador puede crear/activar empleados? → A: El auto-registro queda para otro MVP; el administrador genera y registra las cuentas, y puede consultar sus propios empleados.
- Q: ¿Quién puede consultar la lista y el detalle de empleados de la empresa? → A: Solo administrador.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ingreso seguro al backoffice (Priority: P1)

Como empleado de Rental Visual BA, quiero iniciar sesión con mis credenciales para acceder únicamente a las funciones correspondientes a mi trabajo.

**Why this priority**: Sin un ingreso autenticado y segmentado, la operación interna y la información del negocio quedan expuestas.

**Independent Test**: Crear una cuenta de prueba para cada rol e intentar iniciar sesión con credenciales válidas e inválidas, verificando el acceso y los mensajes resultantes sin depender de otras funcionalidades operativas.

**Acceptance Scenarios**:

1. **Given** un empleado activo creado y registrado por un administrador con credenciales válidas, **When** ingresa sus credenciales, **Then** el sistema inicia su sesión y muestra el espacio de trabajo correspondiente a su rol.
2. **Given** un empleado con credenciales inválidas o una cuenta inactiva, **When** intenta iniciar sesión, **Then** el acceso es rechazado y se muestra un mensaje claro sin revelar cuál dato fue incorrecto.
3. **Given** una sesión autenticada, **When** el empleado cierra sesión, **Then** la sesión deja de permitir acceso a las pantallas protegidas.

### User Story 2 - Operación completa del administrador (Priority: P1)

Como administrador, quiero disponer de todas las funciones del sistema para gestionar empleados, inventario, ubicaciones, alquileres y la información financiera.

**Why this priority**: El administrador necesita una visión y capacidad de gestión integral para operar y supervisar el negocio.

**Independent Test**: Iniciar sesión con un administrador y comprobar que puede visualizar y ejecutar cada acción disponible, incluyendo las acciones restringidas a otros roles.

**Acceptance Scenarios**:

1. **Given** un administrador autenticado, **When** navega por el backoffice, **Then** puede acceder a las áreas operativas, de configuración y financieras.
2. **Given** un administrador autenticado, **When** crea, modifica o elimina un dispositivo o una ubicación, o crea, consulta o actualiza un empleado, **Then** la acción se completa y queda identificada con el usuario actuante.

### User Story 3 - Operación de recepción sin privilegios sensibles (Priority: P1)

Como recepcionista, quiero realizar las tareas operativas de mostrador sin acceder a información financiera ni ejecutar acciones destructivas o de configuración reservadas.

**Why this priority**: La recepción necesita trabajar con rapidez, pero la separación de responsabilidades protege el inventario y la información económica.

**Independent Test**: Iniciar sesión como recepcionista, ejecutar acciones operativas permitidas y comprobar que las tres áreas restringidas permanecen inaccesibles.

**Acceptance Scenarios**:

1. **Given** un recepcionista autenticado, **When** consulta o actualiza clientes, reservas/pre-reservas, alquileres, entregas y devoluciones, **Then** puede completar la acción sin intervención del administrador.
2. **Given** un recepcionista autenticado, **When** intenta eliminar un dispositivo, **Then** la acción no está disponible y el sistema rechaza también cualquier intento directo de ejecutarla.
3. **Given** un recepcionista autenticado, **When** intenta crear una nueva `location`, **Then** la acción no está disponible y el sistema rechaza la operación.
4. **Given** un recepcionista autenticado, **When** intenta abrir información financiera, **Then** no puede visualizarla ni obtenerla por una navegación o acción no autorizada.

### User Story 4 - Registro de devolución por el técnico (Priority: P2)

Como técnico, quiero utilizar el apartado **Registrar devolución** para registrar el check-in de un equipo y dejar asentado su estado técnico.

**Why this priority**: El registro controlado de devoluciones evita pérdidas de trazabilidad y permite actualizar correctamente la disponibilidad del equipo.

**Independent Test**: Iniciar sesión como técnico, registrar una devolución con el checklist de recepción y verificar la transición operativa resultante.

**Acceptance Scenarios**:

1. **Given** un técnico autenticado y un equipo con devolución pendiente, **When** abre **Registrar devolución**, **Then** puede completar el checklist de funcionamiento, accesorios y daños físicos nuevos.
2. **Given** un checklist con las tres respuestas afirmativas, **When** el técnico confirma la devolución, **Then** el equipo queda en `En Depósito` y estado técnico `Óptimo`.
3. **Given** un checklist con al menos una respuesta negativa, **When** el técnico confirma la devolución, **Then** el equipo queda en `En Taller` y estado técnico `En Revisión Técnica`, y puede registrar observaciones.
4. **Given** un técnico autenticado, **When** intenta consultar reservas, información financiera o administrar dispositivos y ubicaciones, **Then** esas funciones no se muestran y la operación es rechazada.

### Edge Cases

- Un empleado debe ser rechazado inmediatamente si su cuenta fue desactivada aunque conserve una sesión o credenciales aparentemente válidas.
- Un empleado que intenta abrir una pantalla restringida mediante un enlace guardado debe recibir una respuesta de acceso denegado y no ver datos parciales.
- Las acciones de eliminación de dispositivos y creación de `location` deben seguir protegidas aunque se invoquen fuera de la navegación visible.
- Una devolución sin completar las tres preguntas obligatorias no puede confirmarse.
- Una devolución repetida o de un equipo sin devolución pendiente debe rechazarse sin alterar su estado.
- El sistema debe conservar la atribución del usuario y la fecha de cada cambio de permiso o de estado operativo.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST permitir que empleados activos inicien y cierren sesión en el backoffice con credenciales individuales; no debe ofrecer auto-registro de empleados desde `login-form.tsx`.
- **FR-002**: El sistema MUST asociar cada cuenta de empleado con exactamente uno de los roles fijos `Administrador`, `Recepcionista` o `Técnico`; no debe permitir permisos personalizados por empleado.
- **FR-003**: El sistema MUST aplicar los permisos del rol tanto a la navegación visible como a cada operación protegida, sin confiar únicamente en ocultar controles.
- **FR-004**: El rol `Administrador` MUST poder acceder y operar todas las áreas y acciones disponibles del sistema, incluyendo inventario, `location`, alquileres, empleados, asignación de los tres roles fijos y finanzas; también MUST poder crear, registrar, consultar, activar y desactivar sus propios empleados.
- **FR-005**: El rol `Recepcionista` MUST poder consultar y actualizar clientes, reservas/pre-reservas, alquileres, entregas y devoluciones, pero MUST NOT poder eliminar dispositivos, crear o modificar `location`, administrar empleados o permisos ni consultar información financiera.
- **FR-006**: El rol `Técnico` MUST disponer únicamente de la vista de equipos asignados y del apartado `Registrar devolución` para realizar el check-in; MUST NOT poder consultar reservas, modificar otros datos, eliminar dispositivos, administrar `location`, empleados o permisos, ni consultar información financiera.
- **FR-007**: El sistema MUST mostrar un espacio de trabajo coherente con el rol autenticado y no debe presentar accesos a funciones que el rol no puede ejecutar.
- **FR-007a**: La lista y el detalle de empleados MUST ser visibles y operables únicamente para el rol `Administrador`.
- **FR-008**: El sistema MUST rechazar con un mensaje de acceso denegado toda operación no autorizada, incluso si se intenta desde una URL, formulario o solicitud directa.
- **FR-009**: El sistema MUST permitir al técnico completar un checklist obligatorio de tres respuestas cerradas: funcionamiento, accesorios completos y daños físicos nuevos.
- **FR-010**: El sistema MUST actualizar una devolución con las reglas de dominio existentes: las tres respuestas afirmativas producen `En Depósito` + `Óptimo`; cualquier respuesta negativa produce `En Taller` + `En Revisión Técnica` y habilita observaciones.
- **FR-011**: El sistema MUST impedir confirmar una devolución incompleta, duplicada o no asociada a una devolución pendiente.
- **FR-012**: El sistema MUST registrar quién y cuándo ejecutó cada alta, baja o modificación de permisos, cada acción de eliminación de dispositivo y cada cambio de estado derivado de una devolución.
- **FR-013**: El sistema MUST impedir que un empleado inactivo acceda a pantallas protegidas o continúe operando con una sesión invalidada.
- **FR-014**: El sistema MUST mantener la gestión de nuevas `location` fuera de las capacidades del recepcionista; la incorporación o modificación de zonas predefinidas queda reservada al administrador.
- **FR-015**: La registración de un nuevo alquiler por parte del recepcionista MUST quedar fuera del alcance operativo de esta entrega y no debe habilitarse como permiso hasta que exista su flujo específico.

### Key Entities

- **Empleado**: Persona que trabaja para la empresa; tiene identidad, credenciales, estado activo/inactivo y un rol.
- **Rol**: Conjunto de permisos que determina las áreas visibles y acciones ejecutables por un empleado.
- **Permiso**: Capacidad individual de consultar o modificar una función del backoffice, incluyendo finanzas, dispositivos, `location` y devoluciones.
- **Sesión**: Acceso autenticado temporal de un empleado, asociado a su identidad y estado actual.
- **Dispositivo**: Equipo físico cuyo ciclo de vida, ubicación y estado técnico pueden ser consultados o modificados según el rol.
- **Location**: Zona física predefinida donde puede ubicarse un dispositivo; no es texto libre.
- **Devolución**: Operación de check-in de un dispositivo que registra el checklist, observaciones, usuario actuante y resultado de estado.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Al menos el 95% de los empleados de prueba inicia sesión y llega al espacio de trabajo correcto en menos de 60 segundos, sin asistencia administrativa.
- **SC-002**: El 100% de los intentos de un recepcionista de eliminar dispositivos, crear `location` o consultar finanzas son rechazados y no exponen datos.
- **SC-003**: El 100% de los intentos de un técnico de acceder a finanzas o ejecutar acciones administrativas son rechazados, mientras que el 100% de los check-ins válidos quedan registrados con su resultado.
- **SC-004**: Un administrador puede acceder a todas las áreas y acciones disponibles desde una única sesión, sin necesitar cambios manuales de permisos durante la operación.
- **SC-005**: Al menos el 90% de los técnicos de prueba completa un registro de devolución válido en menos de 3 minutos cuando el equipo tiene una devolución pendiente.
- **SC-006**: El 100% de las acciones de autorización, eliminación de dispositivos y cambios de estado de devolución conserva el empleado actuante y la fecha para revisión posterior.
- **SC-007**: En pruebas de aceptación, el 100% de las cuentas inactivas y sesiones invalidadas queda sin acceso a funciones protegidas.

## Assumptions

- La autenticación inicial será mediante credenciales individuales de empleado y una sesión protegida; la integración con un proveedor corporativo externo no forma parte de esta entrega.
- El auto-registro de empleados no forma parte de esta entrega; solo el administrador puede generar y registrar cuentas desde el backoffice, y la vista [login-form.tsx](../../frontend/components/admin/login-form.tsx) se usará para iniciar sesión.
- Un empleado tiene un único rol principal en esta primera versión; la combinación de roles no está contemplada.
- El administrador es el único rol autorizado para administrar empleados, asignar los tres roles fijos y administrar la lista normalizada de `location`; no habrá excepciones individuales de permisos en esta versión.
- La información de empleados solo será visible para el administrador; recepción y técnicos no podrán consultar esa sección.
- Las operaciones actuales de recepción comprenden las funciones operativas ya existentes; registrar un nuevo alquiler se implementará en una funcionalidad posterior.
- La información financiera incluye ingresos, precios, tarifas, liquidaciones, costos y cualquier indicador económico del negocio.
- Se reutilizan las reglas de auditoría, estados de inventario y checklist de check-in definidas por la constitución del proyecto.
- La interfaz debe conservar la identidad visual y el comportamiento responsive del backoffice existente.
