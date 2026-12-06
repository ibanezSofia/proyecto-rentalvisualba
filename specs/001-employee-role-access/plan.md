# Implementation Plan: Login y permisos de empleados

**Branch**: `001-employee-role-access` | **Date**: 2026-10-19 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-employee-role-access/spec.md` and the requested Spring Boot/Next.js integration constraints.

## Summary

Implementar autenticación de empleados y autorización basada exclusivamente en los roles fijos Administrador, Recepcionista y Técnico. El backend será un servicio Spring Boot 3 sobre PostgreSQL, con Controller -> Service -> Repository, DTOs validados, auditoría y endpoints protegidos. El frontend Next.js reutilizará [login-form.tsx](../../frontend/components/admin/login-form.tsx), eliminará el auto-registro de esta superficie y segmentará layouts, navegación y llamadas según el rol recibido por la sesión.

El alcance también formaliza el flujo técnico de `Registrar devolución`, incluida la transición determinista de estados y el registro auditable. La implementación no habilitará el registro de alquiler por parte del recepcionista más allá de los contratos necesarios para consultar/actualizar alquileres existentes.

## Technical Context

**Language/Version**: Backend Java 17+ / Spring Boot 3; frontend TypeScript estricto / React 19 / Next.js App Router

**Primary Dependencies**: Spring Web, Spring Validation, Spring Data JPA, Spring Security, PostgreSQL driver; frontend existente con Next.js, Tailwind CSS y lucide-react

**Storage**: PostgreSQL con entidades normalizadas, UUID para empleados/sesiones/auditoría y códigos estables para dispositivos cuando corresponda

**Testing**: JUnit 5, Spring Boot test, MockMvc y pruebas de repositorio/integración en backend; TypeScript/build y pruebas de componentes/flujo en frontend según la infraestructura disponible

**Target Platform**: Servicio web interno desplegable y navegador moderno para el backoffice

**Project Type**: Aplicación web full-stack con API y backoffice administrativo

**Performance Goals**: Inicio de sesión y carga del espacio de trabajo en menos de 60 segundos para el 95% de los empleados de prueba; operaciones protegidas con respuesta suficientemente rápida para mostrador

**Constraints**: No exponer entidades JPA; todos los DTOs deben validarse; toda mutación protegida debe verificar autorización en backend; `location` debe ser una zona predefinida; disponibilidad reservable exige `En Depósito` + `Óptimo` y ausencia de solapamiento

**Scale/Scope**: Tres roles fijos, empleados internos, dispositivos individuales y operaciones de backoffice existentes; sin auto-registro de empleados, permisos personalizados ni proveedor SSO en esta entrega

## Constitution Check

*GATE: Must pass before Phase 0 research and after Phase 1 design.*

- **Arquitectura por capas y contratos**: PASS. El plan separa Controller, Service y Repository, mantiene JPA dentro de persistencia y exige DTOs validados.
- **Frontend tipado y modular**: PASS. Se reutilizan App Router, TypeScript estricto, `app/`, `components/` y `lib/`; se elimina la lógica de auto-registro sin inventar una nueva estética.
- **Inventario determinista**: PASS. El contrato conserva ejes independientes de ubicación/estado técnico y la regla `En Depósito` + `Óptimo`.
- **Experiencia responsive**: PASS. Se modifica la vista existente [login-form.tsx](../../frontend/components/admin/login-form.tsx), manteniendo tokens, componentes y estados explícitos.
- **Trazabilidad y seguridad**: PASS. Se auditan cambios de permisos, sesiones, dispositivos y check-in; la autorización se comprueba también fuera de la navegación visible.
- **Excepciones**: Ninguna.

## Project Structure

### Documentation (this feature)

```text
specs/001-employee-role-access/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── auth-api.md
│   ├── employees-api.md
│   └── returns-api.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/
├── pom.xml
└── src/
    ├── main/java/.../
    │   ├── auth/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── service/
    │   │   └── security/
    │   ├── employee/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── entity/
    │   │   ├── repository/
    │   │   └── service/
    │   ├── returnoperation/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── entity/
    │   │   ├── repository/
    │   │   └── service/
    │   └── audit/
    └── test/java/.../
        ├── auth/
        ├── employee/
        └── returnoperation/

frontend/
├── app/admin/
│   ├── login/page.tsx
│   └── ...role-protected routes
├── components/admin/
│   ├── login-form.tsx
│   ├── auth-guard.tsx
│   └── ...role-aware navigation and views
└── lib/
    ├── auth.ts
    ├── permissions.ts
    └── api.ts
```

**Structure Decision**: Se agrega el backend solicitado como proyecto Spring Boot separado y se conserva la estructura Next.js existente. La autorización se comparte conceptualmente mediante nombres canónicos de roles/permisos, pero la decisión final siempre pertenece al backend.

## Complexity Tracking

No hay violaciones constitucionales que justificar.
