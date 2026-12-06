# Implementation Plan: Pre-reservas persistentes

**Branch**: `004-pre-reservas` | **Date**: 2026-11-03 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/004-pre-reservas/spec.md`

## Summary

Agregar una migración Flyway V10 con `pre_reservations` y `pre_reservation_items`, un módulo backend por capas con DTOs, repositorios, servicio, controlador y auditoría, y conectar el panel admin de pre-reservas a esa API. La disponibilidad se calcula en el backend contra alquileres activos, pre-reservas no rechazadas y el estado físico/técnico de los equipos. Se documenta la correspondencia entre nombres funcionales y tablas reales sin tocar migraciones existentes.

## Technical Context

**Language/Version**: Java 17 + Spring Boot 3.5.6; TypeScript 5.7 + Next.js 16 / React 19

**Primary Dependencies**: Spring Web, Spring Data JPA, Flyway, PostgreSQL, Bean Validation, Spring Security; Next.js App Router, Tailwind, lucide-react

**Storage**: PostgreSQL; `V10__pre_reservations.sql` para pre-reservas y `V11__allow_anonymous_audit_events.sql` para auditoría de solicitudes públicas.

**Testing**: JUnit 5 + Mockito + Spring MockMvc; Vitest; `mvn test`, `pnpm test`, `pnpm build`

**Target Platform**: Backend web service + frontend web app

**Project Type**: Web application (`backend/` + `frontend/`)

**Performance Goals**: Listado de pre-reservas del panel sin degradación perceptible para el volumen operativo del mostrador.

**Constraints**: No modificar migraciones aplicadas; mantener DTOs y auditoría; las operaciones internas requieren roles `ADMINISTRADOR` y `RECEPCIONISTA`; no exponer entidades JPA.

**Scale/Scope**: Módulo de pre-reservas para el panel interno y el formulario público; el catálogo público consume el inventario real. No incluye cuentas de cliente ni ABM público de clientes.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. Arquitectura por capas y contratos**: PASS. Controller -> Service -> Repository, DTOs, UUIDs y auditoría temporal.
- **II. Frontend tipado y modular**: PASS. Tipos en `lib/`, API client separado y componentes existentes reutilizados.
- **III. Inventario y disponibilidad deterministas**: PASS. La disponibilidad se calcula en backend con solapamiento de alquileres/pre-reservas y estado `IN_DEPOT` + `OPTIMAL`.
- **IV. Experiencia consistente y responsive**: PASS. Se conserva el diseño actual del panel y se agregan estados de carga/error.
- **V. Trazabilidad, riesgo y seguridad**: PASS. Auditoría de operaciones internas y públicas; autorización por rol para la gestión interna y rutas públicas limitadas a catálogo/solicitud.

## Project Structure

### Documentation (this feature)

```text
specs/004-pre-reservas/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── plan-name-alignment.md
├── contracts/
│   └── pre-reservations-api.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/java/com/rentalvisualba/prereservation/
├── controller/PreReservationController.java
├── dto/PreReservationRequests.java
├── dto/PreReservationResponse.java
├── entity/PreReservation.java
├── entity/PreReservationItem.java
├── entity/PreReservationStatus.java
├── repository/PreReservationRepository.java
└── service/PreReservationService.java

backend/src/main/resources/db/migration/V10__pre_reservations.sql
backend/src/test/java/com/rentalvisualba/prereservation/PreReservationServiceTest.java
backend/src/test/java/com/rentalvisualba/security/ReceptionistAuthorizationTest.java

frontend/lib/pre-reservas.ts
frontend/lib/pre-reservas-api.ts
frontend/lib/clients-api.ts
frontend/components/admin/pre-reservas-panel.tsx
frontend/components/admin/pre-reserva-form.tsx
```

**Structure Decision**: Se mantiene la estructura existente backend/frontend. El módulo de pre-reservas sigue el patrón de paquetes por dominio usado por `client`, `equipment` y `returnoperation`.

## Complexity Tracking

No constitution violations.
