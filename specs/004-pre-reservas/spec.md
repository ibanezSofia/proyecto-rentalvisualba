# Feature Specification: Pre-reservas persistentes

**Feature Branch**: `004-pre-reservas`

**Created**: 2026-11-03

**Status**: Draft

**Input**: User description: "Crea la migración, entidad y repositorio de pre_reservas con FKs hacia clients y equipment, y conecta el flujo de pre-reservas al backend sin romper el historial de Flyway. Además, documenta o alinea los nombres del plan (alquileres, lineas_detalle, devoluciones) con el esquema real."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Gestionar pre-reservas persistidas (Priority: P1)

Como recepcionista o administrador, quiero crear, consultar y editar pre-reservas vinculadas a clientes y equipos reales, para que las solicitudes del mostrador no dependan de datos locales del navegador.

**Why this priority**: Es la base del flujo de pre-reservas y elimina la pérdida de solicitudes al cambiar de dispositivo o limpiar el navegador.

**Independent Test**: Se crea una pre-reserva desde el panel, se recarga la página y la solicitud sigue visible con el mismo cliente, equipos, fechas e importe.

**Acceptance Scenarios**:

1. **Given** un cliente y equipos existentes, **When** recepción crea una pre-reserva, **Then** la solicitud queda persistida y aparece en el panel tras recargar.
2. **Given** una pre-reserva pendiente, **When** recepción edita cliente, equipos, fechas o importe, **Then** los cambios se conservan y la solicitud mantiene su estado.
3. **Given** una pre-reserva existente, **When** se consulta el listado, **Then** cada solicitud incluye cliente, contacto, equipos, fechas, importe y estado.

---

### User Story 2 - Autorizar sin dobles reservas (Priority: P2)

Como recepcionista o administrador, quiero ver los conflictos de disponibilidad calculados por el backend y no poder autorizar una pre-reserva en conflicto, para evitar dobles reservas.

**Why this priority**: Protege la integridad del inventario y aplica la regla de disponibilidad determinista del proyecto.

**Independent Test**: Se crea una pre-reserva que se solapa con un alquiler activo o con otra pre-reserva no rechazada; el panel la marca en conflicto y la autorización es rechazada.

**Acceptance Scenarios**:

1. **Given** una pre-reserva sin solapamientos, **When** recepción la autoriza, **Then** queda en estado `AUTORIZADA`.
2. **Given** una pre-reserva con equipos ocupados en las fechas pedidas, **When** recepción intenta autorizarla, **Then** el sistema rechaza la autorización y explica el conflicto.
3. **Given** una pre-reserva rechazada, **When** se consulta el listado, **Then** ya no se considera para futuros conflictos.

---

### User Story 3 - Mantener trazabilidad y nombres consistentes (Priority: P3)

Como equipo de desarrollo, quiero que las pre-reservas usen las mismas convenciones de auditoría, DTOs y nombres de esquema que el resto del sistema, para que el plan funcional y la base real no diverjan.

**Why this priority**: Reduce errores de integración y facilita el mantenimiento sin reescribir migraciones existentes.

**Independent Test**: Se revisa la documentación de alineación y se comprueba que cada nombre del plan tiene una tabla real equivalente y que las operaciones de pre-reserva generan auditoría.

**Acceptance Scenarios**:

1. **Given** una pre-reserva creada o modificada, **When** se revisa la auditoría, **Then** existe un evento con actor, acción, recurso e identificador.
2. **Given** los nombres `alquileres`, `lineas_detalle` y `devoluciones`, **When** se consulta la documentación, **Then** se indica su tabla real y no se altera el historial de Flyway.

---

### Edge Cases

- Un cliente o equipo inexistente debe producir un error de validación sin crear registros parciales.
- Un rango con fecha final anterior a la inicial debe rechazarse.
- Una pre-reserva sin equipos o con equipos duplicados debe rechazarse.
- Un equipo en taller, en reparación o en revisión técnica debe marcar conflicto.
- Dos pre-reservas pendientes solapadas no pueden autorizarse ambas.
- Si el backend no está disponible, el panel debe mostrar error y no simular una operación exitosa.
- Los datos de demostración deben poder aplicarse más de una vez sin duplicados.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST persistir pre-reservas con identificador único, cliente, estado, fechas, importe y marcas de auditoría.
- **FR-002**: Cada pre-reserva MUST relacionarse con un cliente existente y con uno o más equipos existentes.
- **FR-003**: El sistema MUST conservar el precio diario aplicado a cada equipo al momento de crear o editar la pre-reserva.
- **FR-004**: El backend MUST exponer listado, alta, edición y cambio de decisión de pre-reservas mediante DTOs, sin exponer entidades JPA.
- **FR-005**: Solo los roles `ADMINISTRADOR` y `RECEPCIONISTA` MUST poder gestionar pre-reservas.
- **FR-006**: El backend MUST calcular la disponibilidad de cada pre-reserva a partir de alquileres activos, otras pre-reservas no rechazadas y el estado físico/técnico de los equipos.
- **FR-007**: El sistema MUST impedir autorizar una pre-reserva con conflicto de disponibilidad.
- **FR-008**: Las altas, ediciones y decisiones MUST registrar auditoría con actor, acción, tipo e identificador del recurso.
- **FR-009**: La migración MUST agregarse como una nueva versión Flyway y MUST NOT modificar migraciones ya aplicadas.
- **FR-010**: La documentación MUST mapear los nombres funcionales `alquileres`, `lineas_detalle` y `devoluciones` a las tablas reales del esquema.
- **FR-011**: El panel de pre-reservas MUST dejar de depender de `localStorage` como fuente de verdad y MUST mostrar estados de carga, error y confirmación.
- **FR-012**: El catálogo público MUST mostrar el inventario real del backend y MUST enviar los UUIDs de equipo asociados a la solicitud.
- **FR-013**: El formulario público MUST pedir nombre, email, teléfono y documento; MUST persistir la solicitud pendiente y calcular su importe con precios vigentes del inventario.
- **FR-014**: El alta pública MUST rechazar equipos no disponibles para el rango solicitado y MUST auditar la operación con actor anónimo, sin exponer los endpoints de gestión.

### Key Entities

- **Pre-reserva**: Solicitud de alquiler asociada a un cliente, con estado `PENDIENTE`, `AUTORIZADA` o `RECHAZADA`, fechas, importe y auditoría.
- **Ítem de pre-reserva**: Equipo incluido en la solicitud, con precio diario aplicado y relación única por pre-reserva.
- **Cliente**: Persona u organización existente que solicita la pre-reserva.
- **Equipo**: Unidad física existente sujeta a disponibilidad.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 100% de las pre-reservas creadas desde el panel se recuperan desde el backend después de recargar o cambiar de navegador.
- **SC-002**: El 100% de las autorizaciones con solapamiento conocido son rechazadas.
- **SC-003**: Una base nueva aplica todas las migraciones sin errores y una segunda ejecución de la carga demo no duplica pre-reservas.
- **SC-004**: Las operaciones de alta, edición y decisión generan un evento de auditoría verificable.
- **SC-005**: El panel muestra error explícito cuando la API falla y no presenta la operación como exitosa.
- **SC-006**: Una solicitud enviada desde el catálogo público queda visible en el panel de pre-reservas tras recargarlo.
- **SC-007**: El importe persistido se calcula en backend con el precio vigente y una solicitud que se solapa con una reserva existente se rechaza.

## Assumptions

- El catálogo público se carga desde el inventario persistido; el formulario solicita datos de identificación y crea un cliente cuando no existe.
- Si un email ya está registrado, se reutiliza solo cuando nombre, teléfono y documento coinciden; si el documento pertenece a otro email, la solicitud requiere asistencia del mostrador.
- No se implementan cuentas de cliente ni acceso público al listado, edición o decisión de pre-reservas.
- Los kits se expanden a sus equipos componentes al persistir la pre-reserva; el importe total se conserva tal como lo confirma el mostrador.
- La disponibilidad es una foto calculada al consultar; no se almacena como verdad permanente.
- El estado de una pre-reserva editada se conserva; si estaba autorizada y deja de ser válida, la siguiente autorización/consulta mostrará el conflicto.
