# Data Model: Login y permisos de empleados

## Employee

Representa una persona interna con acceso al backoffice.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Identificador estable, inmutable |
| `email` | texto | Obligatorio, normalizado a minúsculas, único |
| `displayName` | texto | Obligatorio |
| `role` | enum | Exactamente `ADMINISTRADOR`, `RECEPCIONISTA` o `TECNICO` |
| `active` | booleano | Solo un administrador puede activarlo/desactivarlo |
| `createdAt` / `updatedAt` | fecha-hora | Auditoría temporal automática |

La contraseña no se expone en DTOs y se almacena únicamente como representación segura gestionada por el servicio de autenticación.

## Session

Representa un acceso autenticado revocable.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Identificador de sesión |
| `employeeId` | UUID | Relación con `Employee` |
| `issuedAt` / `expiresAt` | fecha-hora | La sesión expirada se rechaza |
| `revokedAt` | fecha-hora nullable | Se completa al cerrar sesión o invalidar |
| `createdAt` / `updatedAt` | fecha-hora | Auditoría temporal |

Una sesión de un empleado inactivo o revocada no puede autorizar operaciones.

## RolePermissionMatrix

Catálogo estable, no editable por usuario, que define la autorización por rol.

| Rol | Capacidades principales |
|---|---|
| `ADMINISTRADOR` | Todas las áreas; empleados, roles, inventario, `location`, alquileres y finanzas |
| `RECEPCIONISTA` | Clientes, reservas/pre-reservas, alquileres, entregas, devoluciones e inventario operativo; sin eliminar dispositivos, crear/modificar `location`, empleados/permisos ni finanzas |
| `TECNICO` | Equipos asignados y `Registrar devolución`; sin reservas, modificaciones generales, dispositivos, `location`, empleados/permisos ni finanzas |

## Location

Zona física predefinida para ubicar dispositivos.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Identificador estable |
| `name` | texto | Obligatorio, único, nunca texto libre en dispositivos |
| `active` | booleano | Solo administrador configura zonas |
| `createdAt` / `updatedAt` | fecha-hora | Auditoría temporal |

## Device

Equipo físico individual.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID o código estable `EQ-XXX` | Identificador único |
| `locationId` | UUID | Debe apuntar a una `Location` activa |
| `stockStatus` | enum | `EN_DEPOSITO`, `ALQUILADO`, `EN_TALLER` |
| `technicalStatus` | enum | `OPTIMO`, `EN_REPARACION`, `EN_REVISION_TECNICA` |
| `updatedAt` | fecha-hora | Toda transición debe auditarse |

Un dispositivo solo es reservable/publicable cuando `stockStatus=EN_DEPOSITO` y `technicalStatus=OPTIMO`, además de no existir reserva solapada.

## ReturnOperation

Registro de check-in de un dispositivo.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Identificador estable |
| `deviceId` | UUID | Equipo con devolución pendiente |
| `performedBy` | UUID | Técnico actuante |
| `functioning` | booleano | Obligatorio |
| `accessoriesComplete` | booleano | Obligatorio |
| `newPhysicalDamage` | booleano | Obligatorio |
| `observations` | texto nullable | Permitido cuando alguna respuesta es negativa |
| `completedAt` | fecha-hora | Obligatorio al confirmar |

### State transitions

- Todas las respuestas afirmativas: dispositivo => `EN_DEPOSITO` + `OPTIMO`.
- Cualquier respuesta negativa: dispositivo => `EN_TALLER` + `EN_REVISION_TECNICA`; se habilita `observations`.
- Checklist incompleto, devolución inexistente o devolución ya cerrada: rechazar sin mutar datos.

## AuditEvent

Registra acciones sensibles y mutaciones de estado.

| Campo | Tipo conceptual | Reglas |
|---|---|---|
| `id` | UUID | Identificador estable |
| `actorId` | UUID | Empleado actuante |
| `action` | enum/texto | Acción auditable |
| `resourceType` / `resourceId` | texto/UUID | Recurso afectado |
| `occurredAt` | fecha-hora | Obligatorio |
| `metadata` | estructura controlada | Sin contraseñas ni secretos |

Debe existir auditoría para cambios de empleados/roles, eliminación de dispositivos y transiciones derivadas de check-in.
