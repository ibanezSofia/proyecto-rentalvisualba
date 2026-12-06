# Implementation Plan: Rentals Dashboard

**Branch**: `003-rentals-dashboard` | **Date**: 2026-11-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from [spec.md](./spec.md)

## Summary

Agregar persistencia relacional para alquileres e ítems, datos demo repetibles sobre clientes/equipos sembrados de forma determinista, agregaciones reales de dashboard y un endpoint exclusivo para administradores. Reemplazar las métricas locales de Resumen por una consulta tipada, con carga, error y reintento, preservando la identidad visual actual.

## Technical Context

**Language/Version**: Java 17, Spring Boot 3.5.6; TypeScript estricto, React 19 y Next.js 16  
**Primary Dependencies**: Spring Web, Validation, Security, Data JPA, Flyway, PostgreSQL; Tailwind CSS y componentes existentes  
**Storage**: PostgreSQL con JPA y migraciones Flyway  
**Testing**: `mvn test` para backend; `pnpm build` para frontend; validación de migración, consultas, datos y permisos contra PostgreSQL real mediante Docker Compose cuando esté disponible  
**Target Platform**: API Spring Boot y backoffice web  
**Project Type**: Aplicación web con API y frontend separado  
**Performance Goals**: El resumen debe ser una sola consulta de pantalla, con agregaciones acotadas al último semestre y sin leer relaciones completas a memoria  
**Constraints**: Respetar `Controller -> Service -> Repository`, DTOs, UUID, auditoría temporal, migraciones existentes; solo `ADMINISTRADOR` accede a finanzas; disponibilidad usa ubicación `IN_DEPOT` y estado técnico `OPTIMAL`; no filtrar PII ni entidades JPA  
**Scale/Scope**: Alquileres con múltiples equipos, período y precio aplicado por ítem; cuatro KPIs, serie de ingresos de seis meses y top de cinco equipos por operaciones históricas; sin altas/ediciones/cierre de alquiler en esta entrega

## Constitution Check

- **I. Capas y contratos**: PASS. Entidades encapsuladas; API vía DTOs; persistencia PostgreSQL/Flyway; fechas y campos de auditoría.
- **II. Frontend tipado**: PASS. Servicio y tipos en `frontend/lib`; componentes reutilizables con estados explícitos; sin `any`.
- **III. Disponibilidad determinista**: PASS. Disponibilidad derivada de estado de inventario persistido y alquileres vigentes, sin lógica de doble reserva fuera de alcance.
- **IV. UX responsive**: PASS. Reutiliza tarjetas, gráficas, colores y estructura actuales; contempla carga/error/reintento.
- **V. Trazabilidad y seguridad**: PASS. Endpoint protegido por rol en el backend; no se agregan mutaciones de stock/alquiler que requieran auditoría.

## Project Structure

### Documentation (this feature)

```text
specs/003-rentals-dashboard/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── dashboard-summary-api.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/java/com/rentalvisualba/
├── rental/{controller,dto,entity,repository,service}/
└── dashboard/{controller,dto,service}/
backend/src/main/resources/db/migration/
├── V5__rentals_and_rental_items.sql
└── V6__seed_demo_rentals.sql
backend/src/test/java/com/rentalvisualba/
├── rental/
└── dashboard/
frontend/
├── app/admin/(mostrador)/resumen/page.tsx
├── components/admin/{kpi-cards,ingresos-chart,ocupacion-card,dashboard-summary}.tsx
└── lib/dashboard-api.ts
```

**Structure Decision**: Se extiende la aplicación web existente. Alquileres conserva el modelo y acceso a datos en su módulo; Dashboard calcula agregados con un DTO de lectura y un controlador propio. El frontend conserva la ruta, pero extrae la petición y sus estados en componentes/servicios tipados.

## Complexity Tracking

No hay violaciones de la constitución ni dependencias adicionales.
