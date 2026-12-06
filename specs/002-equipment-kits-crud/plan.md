# Implementation Plan: CRUD de Equipos y Kits

**Branch**: `002-equipment-kits-crud` | **Date**: 2026-10-19 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from [spec.md](./spec.md), plus the requested Java 17+/Spring Boot 3, PostgreSQL/JPA, layered API, validated DTOs, and Next.js App Router integration.

## Summary

Implementar el ABM de equipos individuales, kits y zonas físicas con identificadores estables, doble eje de estados, filtros combinables, bloqueo server-side de equipos alquilados, auditoría transaccional y precio diario con controles de +/- 500 y edición manual libre de importes válidos no negativos con hasta dos decimales. Los usuarios autenticados con permisos de inventario podrán crear, consultar y actualizar; solo `ADMINISTRADOR` podrá eliminar. Un equipo incluido en un kit no podrá eliminarse. El backend será la fuente de verdad mediante Controller -> Service -> Repository, DTOs validados y migraciones Flyway sobre PostgreSQL. El frontend reemplazará el estado estático de inventario por servicios tipados y mantendrá la composición visual existente.

## Technical Context

**Language/Version**: Java 17, Spring Boot 3.5.6; TypeScript estricto con React 19/Next.js 16 App Router

**Primary Dependencies**: Spring Web, Validation, Security, Data JPA, Flyway, PostgreSQL; Tailwind CSS y utilidades existentes del frontend

**Storage**: PostgreSQL mediante JPA y migraciones Flyway

**Testing**: Maven tests (unitarios, MockMvc e integración PostgreSQL); TypeScript/build y pruebas de componentes según la infraestructura existente

**Target Platform**: Servicio Spring Boot y navegador moderno para el backoffice web

**Project Type**: Aplicación web con API y frontend separado

**Performance Goals**: El 95% de las consultas filtradas debe responder en menos de 2 segundos con hasta 10.000 equipos; el alta completa debe poder realizarse en menos de 2 minutos

**Constraints**: No exponer entidades JPA; códigos y auditoría inmutables; `Alquilado` solo lo asigna la lógica de alquiler; equipos alquilados no se modifican; `location` solo puede referenciar zonas administradas; precios monetarios con `BigDecimal` y precisión `NUMERIC(12,2)`; crear/consultar/actualizar requiere permiso de inventario; eliminar requiere rol `ADMINISTRADOR`; equipos incluidos en kits no se eliminan

**Scale/Scope**: Hasta 10.000 equipos, kits con múltiples componentes, zonas administradas y usuarios con roles existentes; generación de etiquetas, impresión, cámara y flujo de escaneo QR están fuera de esta entrega

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. Capas y contratos**: PASS. Se mantiene Controller -> Service -> Repository, DTOs validados, JPA encapsulado, PostgreSQL/Flyway, UUID y auditoría temporal.
- **II. Frontend tipado**: PASS. Se usan servicios y tipos en `frontend/lib`, componentes interactivos aislados y no se agrega `any`.
- **III. Disponibilidad determinista**: PASS. Se modelan equipos y kits por separado, dos ejes independientes y disponibilidad derivada por componentes.
- **IV. UX responsive**: PASS. Se reutilizan `InventarioTabla`, tokens, colores y patrones existentes; se agregan estados de carga, vacío, error y confirmación.
- **V. Trazabilidad y seguridad**: PASS para el alcance de esta feature. Mutaciones transaccionales auditan actor/fecha; roles y bloqueo de alquilados se validan en API y UI. QR y escaneo quedan registrados como capacidad constitucional pendiente de una feature separada, no como parte de esta implementación.

## Project Structure

### Documentation (this feature)

```text
specs/002-equipment-kits-crud/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── inventory-api.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/
├── src/main/java/com/rentalvisualba/
│   ├── equipment/{controller,dto,entity,repository,service}/
│   ├── kit/{controller,dto,entity,repository,service}/
│   ├── location/{controller,dto,entity,repository,service}/
│   ├── inventory/{dto,service}/
│   └── audit/{entity,repository,service}/
├── src/main/resources/db/migration/
└── src/test/java/com/rentalvisualba/{equipment,kit,location,inventory}/

frontend/
├── app/admin/(mostrador)/inventario/
├── components/admin/{inventario-tabla,equipo-form,kit-form,location-select}.tsx
└── lib/{inventory-api,inventory-types,status}.ts
```

**Structure Decision**: Se selecciona la aplicación web existente con módulos de dominio separados en `backend/src/main/java/com/rentalvisualba` y componentes/servicios tipados en `frontend/`. El inventario combinado se consulta desde un contrato específico, mientras que equipos, kits y zonas conservan endpoints y reglas de agregado independientes.

## Complexity Tracking

La capacidad QR exigida por la constitución no se implementa en esta feature por decisión explícita de alcance. Debe planificarse y validarse en una feature posterior; no se presenta como resuelta por este plan.
