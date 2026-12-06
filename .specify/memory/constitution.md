<!--
Sync Impact Report
- Version change: unversioned template -> 1.0.0
- Modified principles: placeholder principles -> Arquitectura por capas y contratos;
  Frontend tipado y modular; Inventario y disponibilidad deterministas; Experiencia
  consistente y responsive; Trazabilidad, riesgo y seguridad
- Added sections: Contexto y modelo de negocio; Reglas de dominio y roles;
  Restricciones técnicas y de producto; Flujo de desarrollo y calidad
- Removed sections: none
- Follow-up TODOs: RATIFICATION_DATE remains TODO because the original adoption date
  was not supplied.
-->

# Rental Visual BA Constitution

## Core Principles

### I. Arquitectura por capas y contratos

El backend MUST usar Java 17 o superior, Spring Boot 3 y la cadena
`Controller -> Service -> Repository`. Las entidades JPA MUST permanecer dentro de la capa de
persistencia: toda entrada y salida de API MUST usar DTOs validados, sin exponer entidades JPA
directamente al cliente. La persistencia MUST usar PostgreSQL mediante JPA, identificadores únicos
(UUID o prefijos de negocio como `EQ-XXX`, con al menos tres numeros) y auditoría temporal automática con `createdAt` y
`updatedAt`. La separación de responsabilidades y los contratos explícitos evitan acoplamiento y
preservan la integridad del sistema híbrido.

### II. Frontend tipado y modular

El frontend MUST usar Next.js con App Router, React 19, TypeScript en modo estricto y
Tailwind CSS como base de estilos. Las rutas, layouts, componentes visuales, lógica de
dominio y utilidades MUST mantenerse separadas en sus ubicaciones correspondientes dentro de
`app/`, `components/` y `lib/`. Los componentes reutilizables MUST recibir props y
exponer contratos tipados; se prohíben `any`, datos duplicados y acoplamiento innecesario
entre superficies. Esta estructura mantiene el código navegable y permite integrar una API
sin rehacer la interfaz existente.

### III. Inventario y disponibilidad deterministas

El inventario MUST distinguir ítems físicos individuales de kits. Cada componente físico de un kit
MUST conservar su ID y disponibilidad propia; un kit MUST estar disponible como combo únicamente
cuando todas sus piezas estén presentes, en estado técnico Óptimo y en ubicación En Depósito.
La ubicación física y el estado técnico MUST ser ejes independientes:

- Ubicación física: En Depósito, Alquilado o En Taller.
- Estado técnico: Óptimo, En Reparación o En Revisión Técnica.

La ubicación descriptiva `location` MUST seleccionarse desde un dropdown de zonas predefinidas,
nunca desde texto libre, y no constituye un tercer eje de estados.

Un equipo MUST considerarse reservable y publicable solo cuando su combinación sea exactamente
En Depósito + Óptimo y no existan reservas activas solapadas con las fechas solicitadas. El motor
de disponibilidad MUST usar esta regla simple y verificable, sin Gantt ni algoritmos adicionales.
Así se eliminan dobles reservas y se evita bloquear indebidamente componentes sanos.

### IV. Experiencia consistente y responsive

La interfaz MUST ser Mobile-First, accesible y coherente con la identidad visual existente:
paleta corporativa, tipografías Inter y Space Grotesk, tokens de diseño y componentes UI
reutilizables. La fuente visual entregada por v0 encontrada en `\frontend\` y sus decisiones
de composición MUST preservarse; la IA NO DEBE inventar una estética alternativa cuando exista
una solución equivalente en el código fuente. El trabajo frontend queda limitado a modularizarlo,
integrar estado y conectar formularios y botones con la API Spring Boot.

El catálogo público MUST ofrecer navegación de equipos, detalle, disponibilidad por fechas,
registro e inicio de sesión de clientes y solicitud de alquiler. El backoffice MUST
priorizar lectura rápida y acciones de mostrador; los controles de recepción, entrega,
inventario y pre-reservas deben ser claros en pantallas pequeñas y grandes. Cada estado de
carga, vacío, error y confirmación MUST comunicarse explícitamente al usuario.

### V. Trazabilidad, riesgo y seguridad

Toda modificación de cualquiera de los dos ejes de estado y todo movimiento de stock MUST generar
un log de auditoría con fecha, hora e ID o nombre del usuario actuante. El check-in MUST exigir
un checklist cerrado Sí/No de tres preguntas: funcionamiento, accesorios completos y daños físicos
nuevos. Si las tres respuestas son afirmativas, el equipo MUST pasar a En Depósito + Óptimo. Si
alguna es negativa, MUST pasar automáticamente a En Taller + En Revisión Técnica y recién entonces
habilitar observaciones.

El ABM de clientes MUST mantener un semáforo interno no visible para usuarios finales: Verde para
clientes confiables, Amarillo para mora o demoras de pago y Rojo para daños o conflictos. El nivel
de riesgo MUST poder imponer garantías adicionales, como pagaré o retención de DNI, antes de
confirmar una reserva. Los alquileres diarios regulares MUST operar en ARS; el valor patrimonial,
las penalidades por roturas y los recargos fijos por mora MUST tasarse en USD y liquidarse mediante
conversión automática al valor vigente del dólar MEP.

## Contexto y modelo de negocio

Rental Visual BA alquila equipamiento audiovisual de alto valor patrimonial. El uso de planillas
Excel desnormalizadas provoca dobles reservas, devoluciones sin control y pérdida de equipos.
El producto será un sistema híbrido:

- **Catálogo Web Público:** portal para productoras y freelancers que centraliza registro,
  catálogo, disponibilidad por fecha, presupuestos y vigencias.
- **Backoffice Administrador:** sistema interno de inventario normalizado para ciclo de vida,
  mantenimiento técnico, entregas, devoluciones y control financiero.

## Reglas de dominio y roles

Los dashboards del backoffice MUST estar segmentados por rol y limitar la información al trabajo
necesario:

- **Recepción:** check-in y check-out rápidos, con controles grandes. 
- **Técnico:** evaluación de hardware En Revisión Técnica, sin información financiera.
- **Administrador:** visión global, finanzas, listas de precios y gestión completa del negocio.

El inicio de sesión del backoffice MUST mostrar tarjetas de alertas urgentes con equipos a preparar
o entregar hoy, devoluciones esperadas hoy y clientes con equipos excedidos de fecha.

## Restricciones técnicas y de producto

PostgreSQL es la base relacional de referencia y el modelo MUST estar normalizado para evitar las
ambigüedades del Excel actual. Todas las superficies que modifiquen inventario, reservas,
estados, clientes, tarifas o liquidaciones MUST respetar los contratos DTO y la auditoría
definidos aquí. La disponibilidad pública y la disponibilidad del backoffice MUST consultar la
misma fuente de verdad y aplicar exactamente la regla del Principio III.

La selección de `location` MUST mostrar exclusivamente zonas predefinidas del galpón, tales como
Estante A1, Galpón fondo y Taller técnico. La lista podrá evolucionar mediante configuración
administrativa, pero el empleado nunca podrá introducir una ubicación libre que eluda la
normalización.

## Flujo de desarrollo y calidad

Cada funcionalidad MUST comenzar por una especificación verificable de sus reglas, datos,
permisos y estados afectados. La implementación MUST mantener la arquitectura por capas, DTOs y
auditoría. Antes de integrar un cambio, la revisión MUST comprobar como mínimo:

1. Que no se expongan entidades JPA y que los identificadores y fechas de auditoría estén
   cubiertos.
2. Que las reservas solapadas, kits incompletos y combinaciones de estado no disponible se
   rechacen.
3. Que check-in, cambios de stock y transiciones técnicas produzcan la trazabilidad exigida.
4. Que los permisos de rol, el semáforo interno y la separación de información financiera se
   respeten.
5. Que las pruebas relevantes pasen y que el comportamiento del catálogo y backoffice sea
   consistente.

Los cambios de interfaz MUST partir del código v0 disponible localmente y conservar su intención
visual. Las pruebas de UI generadas por la IA son aceptables únicamente para validar funcionalidad
existente o encontrar errores, no para sustituir el diseño fuente de v0.

## Governance

Esta constitución es la autoridad para decisiones de arquitectura, dominio, UX operativa y
calidad del sistema Rental Visual BA. Toda modificación MUST proponerse como cambio explícito del
documento, describir el impacto en principios y reglas, y ser revisada antes de modificar código
dependiente. Las implementaciones no pueden contradecirla de forma silenciosa; una excepción
requiere quedar documentada junto con su alcance, motivo, riesgo, fecha de expiración y
responsable.

Las enmiendas MUST actualizar el Sync Impact Report, la fecha de última modificación y la versión.
La versión usa SemVer: MAJOR para eliminar o redefinir de forma incompatible una regla; MINOR para
agregar un principio o ampliar materialmente una obligación; PATCH para aclaraciones, correcciones
editoriales o refinamientos sin cambio semántico. Cada revisión de código y cada especificación
de funcionalidades MUST comprobar el cumplimiento aplicable y señalar cualquier excepción.

**Version**: 1.0.0 | **Ratified**: TODO(RATIFICATION_DATE): original adoption date not supplied |
**Last Amended**: 2026-10-19
