# Feature Specification: CRUD de Equipos y Kits

**Feature Branch**: `002-equipment-kits-crud`

**Created**: 2026-10-19

**Status**: Draft

**Input**: User description: "Implementar el CRUD completo de equipamiento individual y Kits, con doble eje de estados, ubicaciones físicas administrables, identificadores estables, filtros de inventario, bloqueo de equipos alquilados y edición rápida del precio diario."

**Scope boundary**: La generación de etiquetas QR, la impresión y el flujo de escaneo quedan explícitamente fuera de esta feature. El código estable solo se entrega como identificador consultable; el trabajo QR deberá planificarse por separado.

## Clarifications

### Session 2026-10-19

- Q: ¿Qué roles pueden crear, editar y eliminar equipos y kits? → A: Todos los roles autenticados con permisos de inventario pueden crear y editar; eliminar solo `ADMINISTRADOR`.
- Q: ¿El precio diario debe aceptar únicamente múltiplos de 500, o también permitir cualquier importe válido cuando se escribe manualmente? → A: Los botones modifican en pasos de 500, pero la escritura manual acepta cualquier importe válido.
- Q: ¿Qué debe ocurrir cuando se intenta eliminar un equipo que forma parte de uno o más kits? → A: Bloquear la eliminación mientras esté en un kit.

## User Scenarios & Testing *(mandatory)*

<!--
  IMPORTANT: User stories should be PRIORITIZED as user journeys ordered by importance.
  Each user story/journey must be INDEPENDENTLY TESTABLE - meaning if you implement just ONE of them,
  you should still have a viable MVP (Minimum Viable Product) that delivers value.

  Assign priorities (P1, P2, P3, etc.) to each story, where P1 is the most critical.
  Think of each story as a standalone slice of functionality that can be:
  - Developed independently
  - Tested independently
  - Deployed independently
  - Demonstrated to users independently
-->

### User Story 1 - Gestionar equipos individuales y kits (Priority: P1)

Como usuario autenticado con permisos de inventario, quiero crear, consultar y modificar equipos individuales y kits; como administrador, también quiero eliminarlos para mantener el inventario real del negocio y sus relaciones de composición.

**Why this priority**: El inventario es la fuente de verdad para publicar disponibilidad, preparar alquileres y controlar devoluciones.

**Independent Test**: Crear un equipo, consultarlo, editar sus datos permitidos, asociarlo a un kit, verificar que un componente incluido en un kit no puede eliminarse y eliminar un equipo independiente cuando no esté comprometido.

**Acceptance Scenarios**:

1. **Given** un usuario autenticado con permisos de inventario, **When** selecciona **Agregar Dispositivo** y completa nombre, precio diario y ubicación válida, **Then** se crea un equipo con un identificador estable único, estado de ubicación `En Depósito` y estado técnico `Óptimo`.
2. **Given** un equipo no alquilado, **When** el usuario autorizado modifica sus datos, **Then** los cambios se guardan y el identificador permanece sin cambios.
3. **Given** un kit con equipos individuales existentes, **When** el administrador lo crea y selecciona sus componentes, **Then** el kit conserva la asociación y cada componente mantiene su propio identificador y disponibilidad.
4. **Given** un equipo que no está alquilado, comprometido por una operación activa ni incluido en un kit, **When** el administrador solicita eliminarlo, **Then** el sistema pide confirmación y lo elimina sin afectar identificadores de otros equipos; un rol no administrador no puede ejecutar esa acción.

---

### User Story 2 - Controlar estados y ubicaciones físicas (Priority: P1)

Como usuario autorizado de inventario, quiero distinguir la ubicación operativa del estado técnico y asignar una zona física predefinida para conocer dónde está cada equipo y si puede utilizarse.

**Why this priority**: La operación necesita separar disponibilidad logística de condición técnica, evitando que una sola etiqueta o un texto libre produzca inventario ambiguo.

**Independent Test**: Editar un equipo no alquilado, cambiar cada eje y su zona mediante listas válidas, y comprobar que los valores se muestran por separado y respetan las reglas de transición.

**Acceptance Scenarios**:

1. **Given** un equipo no alquilado, **When** el usuario selecciona un estado de ubicación, **Then** solo puede elegir `En Depósito` o `En Taller`; `Alquilado` no está disponible como asignación manual.
2. **Given** un equipo no alquilado, **When** el usuario selecciona el estado técnico, **Then** puede elegir exactamente `Óptimo`, `En Reparación` o `En Revisión Técnica`.
3. **Given** zonas administradas existentes, **When** el usuario asigna `location`, **Then** la selección proviene exclusivamente de esas zonas y no existe entrada de texto libre.
4. **Given** un administrador, **When** agrega una zona desde el selector de ubicación, **Then** la nueva zona queda disponible para futuras asignaciones y conserva un nombre único.
5. **Given** un equipo alquilado, **When** cualquier usuario intenta editarlo, **Then** todos sus controles de edición quedan bloqueados y la operación también es rechazada si se intenta fuera de la interfaz.

---

### User Story 3 - Encontrar y revisar inventario (Priority: P1)

Como usuario de inventario, quiero filtrar y buscar equipos y kits por sus atributos para localizar rápidamente los recursos disponibles, en reparación o asociados a una zona.

**Why this priority**: La búsqueda rápida reduce errores de preparación y permite responder consultas de alquiler con información consistente.

**Independent Test**: Aplicar cada filtro de manera aislada y combinada sobre un inventario con datos variados, verificando que cada resultado cumple todos los criterios activos.

**Acceptance Scenarios**:

1. **Given** un inventario con varias categorías y estados, **When** el usuario filtra por categoría, stock, estado técnico, zona, estado de ubicación o estado combinado, **Then** solo aparecen los elementos que cumplen todos los filtros seleccionados.
2. **Given** equipos con nombres e identificadores distintos, **When** el usuario busca por nombre o identificador, **Then** se muestran coincidencias relevantes sin modificar los datos.
3. **Given** un kit incompleto o con un componente no disponible, **When** el usuario consulta su disponibilidad, **Then** el kit no se presenta como disponible para alquiler.

---

### User Story 4 - Identificar y valorar equipos (Priority: P2)

Como usuario autorizado, quiero reconocer cada equipo mediante un código estable y ajustar su precio diario con incrementos rápidos para preparar cotizaciones sin errores.

**Why this priority**: La identificación persistente permite localizar y auditar cada equipo sin ambigüedades, y el precio actualizado es necesario para presupuestar alquileres.

**Independent Test**: Crear un equipo, comprobar su código, simular su lectura como identificador y aumentar o reducir su precio en pasos de 500 sin perder precisión.

**Acceptance Scenarios**:

1. **Given** un equipo nuevo, **When** se confirma su alta, **Then** se genera y muestra un código único con formato `EQ-XXX` o un UUID.
2. **Given** un equipo no alquilado, **When** el usuario utiliza los controles de precio, **Then** el precio aumenta o disminuye exactamente en 500 por acción; cuando escribe manualmente, se acepta cualquier importe numérico válido no negativo.
3. **Given** un equipo alquilado, **When** el usuario intenta cambiar el precio o el código, **Then** la modificación se bloquea.

### Edge Cases

- Un nombre, precio o ubicación faltante o inválido impide guardar el alta y comunica qué dato debe corregirse.
- No se puede crear otro equipo con un código ya existente ni reutilizar un código eliminado.
- Una zona no puede eliminarse si está asignada a equipos; el sistema debe informar el motivo y conservar la integridad del inventario.
- Un equipo incluido en uno o más kits no puede eliminarse; el sistema debe informar los kits afectados.
- Un kit no puede incluirse a sí mismo, repetirse como componente ni incluir una pieza inexistente.
- Si un kit pierde un componente, cambia a una combinación no disponible y no debe mostrarse como disponible para alquiler.
- Los filtros sin resultados muestran un estado vacío explícito y permiten limpiar los criterios.
- Los cambios de estado, ubicación, precio, asociación de kit y eliminación deben conservar quién los realizó y cuándo.
## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST permitir a usuarios autenticados con permisos de inventario crear, consultar y actualizar equipos individuales y kits; solo `ADMINISTRADOR` puede eliminarlos, toda eliminación requiere confirmación y un equipo incluido en un kit no puede eliminarse.
- **FR-002**: El sistema MUST crear equipos desde **Agregar Dispositivo**, solicitando nombre, precio diario y una ubicación física válida.
- **FR-003**: El sistema MUST generar automáticamente un identificador estable único por equipo, usando el formato `EQ-XXX` o UUID, y no debe cambiarlo durante la vida del equipo. La generación o lectura QR no forma parte de este requisito.
- **FR-004**: El sistema MUST conservar identificadores individuales de los componentes de un kit y permitir consultar la composición de cada kit.
- **FR-005**: El sistema MUST representar de forma independiente el eje de ubicación con los valores exactos `En Depósito`, `Alquilado` y `En Taller`, y el eje técnico con los valores exactos `Óptimo`, `En Reparación` y `En Revisión Técnica`.
- **FR-006**: El sistema MUST iniciar un equipo nuevo en `En Depósito` y `Óptimo`; el término de interfaz `Operativo`, si existe, MUST presentarse como `Óptimo` para mantener una única denominación oficial.
- **FR-007**: El sistema MUST impedir que un usuario asigne manualmente `Alquilado`; ese valor solo puede resultar de la lógica de alquiler.
- **FR-008**: El sistema MUST impedir toda modificación de un equipo o kit mientras esté alquilado, incluyendo nombre, precio, ubicación, estados, composición e identificador.
- **FR-009**: El sistema MUST permitir asignar `location` únicamente mediante una lista de zonas predefinidas y MUST rechazar valores que no pertenezcan a ella.
- **FR-010**: El sistema MUST permitir que solo el rol `ADMINISTRADOR` agregue nuevas zonas desde el flujo de selección; los demás roles no deben ver ni ejecutar esa acción.
- **FR-011**: El sistema MUST impedir eliminar zonas que estén en uso y debe comunicar los equipos afectados.
- **FR-012**: El sistema MUST ofrecer filtros combinables por categoría, stock, estado técnico, zona, estado de ubicación y estado combinado, además de búsqueda por nombre e identificador.
- **FR-013**: El sistema MUST aplicar simultáneamente todos los criterios activos y mostrar un estado vacío cuando no haya coincidencias.
- **FR-014**: El sistema MUST considerar un kit disponible solo cuando todos sus componentes estén presentes, en `En Depósito` y `Óptimo`.
- **FR-015**: El sistema MUST ofrecer un campo de precio diario con controles para aumentar o disminuir el valor en pasos exactos de 500; la escritura manual MUST aceptar cualquier importe numérico válido no negativo con como máximo dos decimales, con la misma validación en frontend y backend.
- **FR-016**: El sistema MUST registrar fecha, hora y usuario de toda modificación de estado, stock, ubicación, precio, composición o eliminación.
- **FR-017**: El sistema MUST mostrar cada estado de los desplegables con su color visual definido por la experiencia existente, manteniendo nombres y colores consistentes entre listado, detalle y formularios.
- **FR-018**: El sistema MUST conservar los datos de equipos individuales y kits al recargar o volver a consultar el inventario.

### Key Entities

- **Equipo individual**: Unidad física alquilable con identificador estable, nombre, categoría, precio diario, ubicación física, estado de ubicación, estado técnico y trazabilidad.
- **Kit**: Conjunto nombrado de equipos individuales que se ofrece como unidad comercial y cuya disponibilidad depende de todos sus componentes.
- **Zona del galpón**: Ubicación física predefinida y administrable, con nombre único y relación con los equipos asignados.
- **Registro de auditoría**: Evidencia de usuario, fecha, hora, acción y valores relevantes de los cambios de inventario.
- **Stock y disponibilidad**: Resultado consultable de la existencia física, su estado y las reglas que determinan si un equipo o kit puede alquilarse.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un usuario autorizado puede dar de alta un equipo completo, incluyendo ubicación, en menos de 2 minutos en al menos 9 de cada 10 intentos.
- **SC-002**: Al menos el 95% de las búsquedas y combinaciones de filtros muestran resultados o un estado vacío correcto en menos de 2 segundos para inventarios de hasta 10.000 equipos.
- **SC-003**: El 100% de los equipos nuevos tiene un identificador único, persistente y visible inmediatamente después del alta.
- **SC-004**: El 100% de los equipos alquilados rechaza modificaciones de datos desde cualquier punto de acceso.
- **SC-005**: Al menos el 95% de los usuarios de inventario identifica correctamente ubicación y estado técnico en una prueba de 20 registros, sin confundir ambos ejes.
- **SC-006**: El 100% de las disponibilidades de kits coincide con la regla de que todos sus componentes estén presentes, en `En Depósito` y `Óptimo`.
- **SC-007**: El 100% de los cambios cubiertos por auditoría puede atribuirse a un usuario y una fecha/hora consultables.

## Assumptions

- Los roles y permisos existentes determinan qué usuarios tienen permisos de inventario para crear, consultar y actualizar; solo `ADMINISTRADOR` puede eliminar equipos o kits. Esta funcionalidad no redefine el modelo general de acceso.
- Los botones de precio incrementan o decrementan 500, pero no se exige que el valor manual sea múltiplo de 500; los importes manuales deben ser numéricos, no negativos y tener como máximo dos decimales. Los valores con más de dos decimales se rechazan sin redondeo silencioso.
- La lógica de alquiler es la única responsable de pasar un equipo a `Alquilado`; el CRUD solo permite `En Depósito` y `En Taller` como ubicaciones operativas seleccionables.
- `Óptimo` es la denominación oficial del estado técnico inicial; “Operativo” se interpreta como una referencia funcional equivalente y no como un cuarto estado.
- Las categorías, el stock disponible y las reservas/alquileres existentes ya están disponibles para consulta del inventario.
- Las zonas iniciales pueden incluir `Estante A1`, `Galpón fondo` y `Taller técnico`; el administrador podrá agregar otras con nombre único.
- La generación de etiquetas, impresión, cámara y flujo de escaneo QR quedan fuera de esta versión y no forman parte de sus criterios de aceptación.
- La eliminación se limita a registros que no estén alquilados ni comprometidos con operaciones activas; no se exige borrado físico de la auditoría.
