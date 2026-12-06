# Implementation Plan: Customer Management

**Branch**: `Feature/Administracion-de-clientes` | **Date**: 2026-11-04 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/005-customer-admin/spec.md`. The user requested the existing project technologies: Java/Spring Boot and React, with the customer screen modeled after employee management.

## Summary

Deliver an administrator/receptionist customer-management surface matching the existing employee-management experience, with customer-specific fields, search and pagination, edits, and active/inactive handling. Extend the existing Java 17/Spring Boot client domain and React 19/Next.js App Router frontend. Preserve the client-selection API used by pre-reservations, keep inactive customers out of new operations, enforce unique email, phone, and document number across active and inactive records while allowing duplicate display names, and restrict inactivation/reactivation to administrators.

## Technical Context

**Language/Version**: Java 17; TypeScript 5.7 with React 19.

**Primary Dependencies**: Spring Boot 3.5.6 (Web, Validation, Security, Data JPA), Hibernate/JPA, Flyway; Next.js 16 App Router, React, Tailwind CSS, Vitest and Testing Library.

**Storage**: PostgreSQL via Spring Data JPA and Flyway migrations.

**Testing**: Backend JUnit 5/Spring Boot Test with Mockito and Spring Security Test (`mvn test` in `backend`); frontend Vitest and Testing Library (`pnpm test` in `frontend`).

**Target Platform**: Existing web application: Spring Boot backend and responsive browser-based Next.js/React backoffice.

**Project Type**: Full-stack web application.

**Performance Goals**: For 10,000 customer records, customer search must have a 95th-percentile response time under one second; searches cover all records in the selected status before pagination.

**Constraints**: Follow `Controller -> Service -> Repository`; expose validated DTOs, not JPA entities; retain existing pre-reservation customer selection behavior; email, phone, and document number are unique across active and inactive records, while display names may repeat; only Admin may inactivate or reactivate; preserve existing client relationships and history.

**Scale/Scope**: One administrative route, integrated into desktop and mobile navigation; extend the existing client CRUD domain and database record with active/inactive lifecycle and list filtering/pagination.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Gate | Plan assessment |
|---|---|---|
| I. Layered architecture and contracts | Spring Boot controller/service/repository, validated DTOs, PostgreSQL/JPA | Pass: all changes extend the existing client layers and expose DTO contracts. |
| II. Typed, modular frontend | Next.js App Router, React 19, strict TypeScript; no `any` | Pass: add a route and modular admin UI/API integration in the existing frontend. |
| III. Deterministic inventory | No inventory or availability behavior changed | Pass: outside feature scope. |
| IV. Consistent responsive UX | Preserve employee-management patterns, design tokens, responsive navigation and explicit states | Pass: use the existing employee UI as the visual reference and update desktop and mobile navigation. |
| V. Traceability and security | Enforce role permissions, preserve internal risk data and log customer changes | Pass: server-side role checks and existing audit-event service; do not expose risk data in end-user/client selection surfaces. |

No constitution exceptions or complexity waivers are required.

## Project Structure

### Documentation (this feature)

```text
specs/005-customer-admin/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── clients-admin.md
└── tasks.md              # Created by /speckit-tasks, not by this command
```

### Source Code (repository root)

```text
backend/
├── src/main/java/com/rentalvisualba/client/
│   ├── controller/
│   ├── dto/
│   ├── entity/
│   ├── repository/
│   └── service/
├── src/main/resources/db/migration/
└── src/test/java/com/rentalvisualba/client/

frontend/
├── app/admin/(mostrador)/clientes/
├── components/admin/
├── components/admin/admin-sidebar.tsx
├── components/admin/admin-topbar.tsx
├── lib/clients-api.ts
└── components/admin/*test.tsx
```

**Structure Decision**: Extend the existing full-stack web application in place. The customer administration route belongs beside `app/admin/(mostrador)/empleados`; reusable view logic belongs in `components/admin`; API types and calls belong in `lib/clients-api.ts`. The create/edit form is embedded in the Clientes page and follows the employee-management layout rather than using a modal or drawer. Backend behavior remains in the existing `client` package, and schema evolution uses a new Flyway migration. Update both the desktop sidebar and mobile topbar so navigation is consistent.

## Constitution Check (Post-Design)

| Principle | Post-design result |
|---|---|
| I. Layered architecture and contracts | Pass: define explicit request/response contracts and keep persistence details behind service/repository layers. |
| II. Typed, modular frontend | Pass: typed API models and React components, reusing current UI primitives and avoiding `any`. |
| III. Deterministic inventory | Pass: no inventory behavior is changed. |
| IV. Consistent responsive UX | Pass: follow employee-management design and expose Clientes in both navigation layouts. |
| V. Traceability and security | Pass: Admin/Receptionist authorization for normal operations, Admin-only lifecycle controls, and audit events for mutations. |

No unresolved design gates remain.

## Complexity Tracking

No constitution violations or additional architectural projects are introduced.
