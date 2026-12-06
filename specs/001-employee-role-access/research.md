# Research: Login y permisos de empleados

## Decision: Backend separado con autorización centralizada

- **Decision**: Crear un servicio `backend/` con Spring Boot 3, Spring Security, JPA y PostgreSQL. El backend será la autoridad para autenticar, autorizar y auditar.
- **Rationale**: La constitución exige Java 17+, capas Controller -> Service -> Repository, DTOs y PostgreSQL. La UI no puede proteger por sí sola operaciones invocadas directamente.
- **Alternatives considered**: Mantener `localStorage` como autenticación definitiva (rechazado por no proteger datos ni operaciones del servidor); implementar autorización solo en componentes Next.js (rechazado por ser evadible).

## Decision: Tres roles fijos sin permisos por empleado

- **Decision**: `ADMINISTRADOR`, `RECEPCIONISTA` y `TECNICO` son los únicos roles. Cada empleado tiene exactamente uno y no se permiten excepciones individuales.
- **Rationale**: La decisión fue confirmada durante la clarificación; reduce combinaciones contradictorias y permite una matriz auditable y testeable.
- **Alternatives considered**: Roles configurables y permisos adicionales por usuario (reservados para una futura evolución).

## Decision: Creación administrativa de empleados

- **Decision**: El auto-registro se elimina de `login-form.tsx`. Solo un administrador puede crear, consultar, activar, desactivar y cambiar el rol de empleados.
- **Rationale**: Evita que una persona no autorizada obtenga acceso al backoffice y coincide con el alcance confirmado.
- **Alternatives considered**: Auto-registro con aprobación posterior (reservado para otro MVP).

## Decision: Sesión autenticada con token protegido

- **Decision**: La primera versión usará sesión de servidor gestionada por Spring Security/Spring Session y expuesta mediante cookie segura, HttpOnly y SameSite restringido. La sesión tendrá expiración y revocación asociada al estado activo del empleado. La UI recibirá solo el perfil/rol necesario.
- **Rationale**: Evita almacenar credenciales o tokens en `localStorage`, permite invalidar sesiones y mantiene la autorización fuera del cliente.
- **Alternatives considered**: Sesión completa en `localStorage` (actual prototipo; no válida para producción); JWT con refresh token rotatorio (útil para múltiples servicios, pero agrega revocación/denylist); SSO corporativo (fuera del alcance).

## Decision: Hash de contraseñas en backend

- **Decision**: Las contraseñas se validarán y almacenarán en backend con un algoritmo adaptativo como BCrypt o Argon2id; nunca se reutilizará el SHA-256 actual del navegador.
- **Rationale**: SHA-256 es rápido y no es adecuado para proteger contraseñas. El backend debe impedir que hashes o credenciales aparezcan en DTOs.
- **Alternatives considered**: Mantener el hash del cliente (rechazado por seguridad); almacenar contraseñas en texto plano (prohibido).

## Decision: Check-in como operación transaccional

- **Decision**: `Registrar devolución` valida un checklist cerrado de tres respuestas y actualiza devolución, estado de ubicación/stock, estado técnico y auditoría dentro de una única operación.
- **Rationale**: Impide estados parciales y aplica la regla constitucional: tres afirmativas => `En Depósito` + `Óptimo`; alguna negativa => `En Taller` + `En Revisión Técnica`.
- **Alternatives considered**: Actualizar primero la devolución y luego el dispositivo en llamadas separadas (rechazado por riesgo de inconsistencia).

## Decision: Contratos DTO versionados por recurso

- **Decision**: Documentar contratos de autenticación, empleados y devoluciones en Markdown y mantener requests/responses explícitos, con errores de autorización uniformes.
- **Rationale**: Facilita pruebas contractuales, evita exponer entidades JPA y permite que el frontend se integre sin duplicar reglas.
- **Alternatives considered**: Compartir entidades JPA con Next.js (prohibido por la constitución).

## Current-state integration findings

- El frontend actual guarda usuarios y sesiones en `localStorage`, inicia el formulario en modo registro y no tiene cliente HTTP ni roles.
- [auth-guard.tsx](../../frontend/components/admin/auth-guard.tsx) solo aporta redirección y estado visual; no puede considerarse una barrera de seguridad.
- La navegación actual es común a todos los empleados y aún no existen rutas de empleados, finanzas o `Registrar devolución`.
- No existe `backend/`; el proyecto Spring Boot y su persistencia deben crearse desde cero.
- `next.config.mjs` permite ignorar errores de TypeScript; esa configuración debe retirarse o corregirse antes de considerar confiable la integración tipada.
