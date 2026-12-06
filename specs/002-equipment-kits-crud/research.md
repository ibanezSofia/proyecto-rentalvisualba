# Research: CRUD de Equipos y Kits

## Decision: Agregados separados para equipos, kits y zonas

**Rationale**: Un equipo físico debe poder cambiar su estado y disponibilidad sin cargar o mutar el kit completo. La relación `KitComponent` mantiene los IDs de los equipos y permite auditoría y futuras cantidades/orden.

**Alternatives considered**: Hacer del kit el agregado padre de sus equipos acoplaría el ciclo de vida físico al comercial; una jerarquía genérica de inventario agregaría complejidad sin resolver las reglas de disponibilidad.

## Decision: UUID interno y código público `EQ-XXXXXX` inmutable

**Rationale**: El UUID protege las relaciones internas y el código legible sirve para búsqueda y auditoría. La secuencia de PostgreSQL evita colisiones concurrentes y no reutiliza códigos eliminados; nunca se acepta el código en DTOs de alta/edición. QR queda fuera de esta feature.

**Alternatives considered**: Solo UUID es válido pero menos operativo; calcular `MAX + 1` en Java es inseguro ante concurrencia y puede reutilizar códigos.

## Decision: Estados persistidos como códigos estables y etiquetas en DTO

**Rationale**: Se guardan `IN_DEPOT`, `RENTED`, `IN_WORKSHOP` y `OPTIMAL`, `IN_REPAIR`, `UNDER_TECHNICAL_REVIEW`; los DTOs entregan también las etiquetas exactas en español. Esto preserva contratos y permite que frontend centralice colores sin persistir textos acentuados.

**Alternatives considered**: Persistir etiquetas españolas directamente coincide con la UI actual, pero dificulta migraciones y localización.

## Decision: Alquilado pertenece al dominio de alquiler

**Rationale**: El CRUD rechaza cualquier solicitud que intente asignar `RENTED` y bloquea todas las mutaciones si el estado actual es alquilado. La UI deshabilita controles, pero la API es la autoridad.

**Alternatives considered**: Solo ocultar/deshabilitar en frontend no protege clientes HTTP directos ni concurrencia.

## Decision: Disponibilidad de kits derivada en lectura

**Rationale**: Un kit está disponible solo si cada componente existe, está `IN_DEPOT` y `OPTIMAL`. No se persiste el booleano para evitar inconsistencias cuando cambia un componente.

**Alternatives considered**: Persistir disponibilidad exigiría sincronización para cada cambio y puede quedar obsoleta.

## Decision: DTOs separados, validación declarativa y reglas en Service

**Rationale**: `@Valid` valida campos; el Service valida relaciones, estados, rol, alquiler, duplicados y composición. `BigDecimal` con escala 2 y `NUMERIC(12,2)` evita errores monetarios y `@Version` detecta ediciones concurrentes.

**Alternatives considered**: Binding directo de entidades expone campos de auditoría/identidad; `double` no es apropiado para precios.

## Decision: Separar permisos de mutación y eliminación

**Rationale**: Los roles autenticados con permiso de inventario pueden crear, consultar y actualizar; solo `ADMINISTRADOR` puede eliminar. Esto permite la operación diaria sin entregar una acción destructiva amplia, y la autorización se aplica en API además de ocultarse/deshabilitarse en UI.

**Alternatives considered**: Restringir todo el CRUD al administrador reduce la operación; permitir eliminar a cualquier editor rompe la separación de responsabilidades.

## Decision: Botones de precio discretos y escritura manual continua

**Rationale**: Cada control rápido suma o resta exactamente 500, pero la escritura manual acepta cualquier importe válido no negativo. La misma validación monetaria se aplica en backend y frontend, sin exigir múltiplos de 500.

**Alternatives considered**: Exigir múltiplos de 500 impediría tarifas manuales legítimas; eliminar la edición manual no satisface la necesidad operativa.

## Decision: Bloquear eliminación de equipos incluidos en kits

**Rationale**: La integridad referencial del kit se preserva bloqueando la eliminación y devolviendo los kits afectados. La relación permanece auditable y no se crean kits incompletos por una acción destructiva.

**Alternatives considered**: Quitar automáticamente el componente deja kits incompletos y produce cambios implícitos de composición.

## Decision: Mutaciones y auditoría en una misma transacción

**Rationale**: Alta, edición, eliminación, cambios de zonas/composición y su evento de auditoría deben confirmar o revertir juntos. Las lecturas de filtros serán `readOnly`.

**Alternatives considered**: Auditoría asíncrona puede perder eventos si falla la transacción o el proceso.

## Decision: Inventario filtrado server-side y paginado

**Rationale**: La meta de 10.000 equipos y filtros combinables no debe depender de estado en memoria React. `Specification`/Criteria permite combinar nombre, código, categoría, estados, zona, tipo y disponibilidad; índices cubren columnas de filtro y joins.

**Alternatives considered**: Filtrar todo en React escala mal y puede mostrar datos obsoletos; una consulta monolítica sería menos extensible.

## Decision: Contratos REST versionados y cliente tipado

**Rationale**: Se agregan endpoints de inventario, equipos, kits y zonas con DTOs explícitos. Next.js conserva páginas server cuando no son interactivas y limita `use client` a tabla/formularios; servicios tipados invalidan o recargan después de mutaciones.

**Alternatives considered**: Mantener `lib/data.ts` como fuente principal impide persistencia y consistencia entre usuarios.

## Decision: Migraciones Flyway e índices explícitos

**Rationale**: El proyecto ya usa Flyway, UUID y timestamps con zona horaria. Se agregan tablas normalizadas, claves foráneas, restricciones únicas/check e índices para filtros.

**Alternatives considered**: `ddl-auto=update` no controla cambios ni expresa de forma segura todas las restricciones.
