# Rental Visual BA

Sistema de alquiler de equipamiento audiovisual con un catálogo público para clientes y un backoffice para la operación interna.

La constitución del proyecto, con las reglas completas de arquitectura y negocio, está en [`.specify/memory/constitution.md`](.specify/memory/constitution.md).

## Stack

- **Backend:** Java 17, Spring Boot 3.5, Spring Data JPA, Spring Security, Flyway y PostgreSQL.
- **Frontend:** Next.js 16 (App Router), React 19, TypeScript estricto, Tailwind CSS 4 y Vitest.
- **Base de datos:** PostgreSQL 17 (migraciones con Flyway).

## Estructura

```text
backend/
  src/main/java/com/rentalvisualba/  # API organizada por dominio
  src/main/resources/application.yml # configuración (lee variables de entorno)
  src/main/resources/db/migration/   # migraciones Flyway (V1..V20)
  src/test/                          # tests de backend
frontend/
  app/          # rutas y layouts del catálogo y backoffice
  components/   # componentes cliente, admin y UI compartida
  lib/          # API, tipos, estado y utilidades
specs/          # especificaciones, planes y tareas por funcionalidad
.specify/       # constitución y herramientas de Spec Kit
.github/skills/ # comandos de Spec Kit para GitHub Copilot
```

## Requisitos

- **Docker** (Docker Desktop con Docker Compose) para la ejecución recomendada.
- Para ejecución local sin Docker: **Java 17+**, **Maven**, **Node.js 22**, **pnpm 12** y **PostgreSQL 17**.
- El frontend pinea `pnpm@12.3.4` (ver `packageManager` en `frontend/package.json`); si no lo tenés, activalo con `corepack enable`.

## Ejecución con Docker (recomendado)

Desde la raíz del repositorio:

```powershell
Copy-Item .env.example .env
```

Editá `.env` y cambiá al menos `POSTGRES_PASSWORD` e `INITIAL_ADMIN_PASSWORD`. Docker Compose lee `.env` (no `.env.example`).

- `INITIAL_ADMIN_EMAIL` / `INITIAL_ADMIN_PASSWORD` crean un administrador **solo si ese correo no existe**; no cambian la contraseña de cuentas ya creadas.
- `POSTGRES_PORT` por defecto es `5433` para evitar choques con un PostgreSQL local en `5432`.
- En despliegues HTTPS poné `SESSION_COOKIE_SECURE=true` y `CUSTOMER_SESSION_COOKIE_SECURE=true`.

Levantá todo (base de datos + backend + frontend):

```powershell
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080
- PostgreSQL: `localhost:5433`

Flyway aplica las migraciones automáticamente al iniciar el backend. La base persiste en el volumen `postgres_data`.

Comandos útiles:

```powershell
docker compose up --build -d   # en segundo plano
docker compose down            # detener sin borrar datos
docker compose down -v         # detener y borrar los datos persistidos
```

## Ejecución local sin Docker

Necesitás un PostgreSQL local con una base llamada `rental_visual_ba`. Las migraciones Flyway se aplican solas al iniciar el backend.

### Backend

Spring Boot **no** carga archivos `.env` automáticamente: hay que exportar las variables en el entorno. Si no las definís, `application.yml` usa estos valores por defecto (usuario `postgres`, password `postgres`, base en `localhost:5432`).

```text
DATABASE_URL=jdbc:postgresql://localhost:5432/rental_visual_ba
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=tu-clave-local
INITIAL_ADMIN_EMAIL=admin@example.com
INITIAL_ADMIN_PASSWORD=tu-clave-local
INITIAL_ADMIN_NAME=Administrador
```

Luego:

```powershell
cd backend
mvn spring-boot:run
```

El backend queda en http://localhost:8080.

### Frontend

```powershell
cd frontend
pnpm install
pnpm dev
```

El frontend queda en http://localhost:3000. La URL del backend se toma de `NEXT_PUBLIC_API_URL` y, si no está definida, usa `http://localhost:8080` (ver `frontend/next.config.mjs`).

## Pruebas

```powershell
cd backend
mvn test        # tests del backend

cd frontend
pnpm test       # Vitest (una corrida)
pnpm test:watch # Vitest en modo watch
```

## Reglas de contribución y de negocio

- La interfaz existente en `frontend/` es la referencia visual entregada por v0. Antes de crear o rediseñar pantallas, revisá las rutas y componentes existentes; conservá la identidad, composición, tipografías y estilos. El trabajo visual debe enfocarse en modularizar, conectar datos y hacer funcionar formularios y acciones.
- En el backend, mantené el flujo **Controller → Service → Repository**. Las APIs reciben y devuelven DTOs validados; no expongas entidades JPA.
- Para inventario, mantené separados **ubicación física** y **estado técnico**. Un equipo solo se puede reservar si está **En Depósito + Óptimo** y no tiene otra reserva que se solape con las fechas pedidas.
- El catálogo público consulta `GET /api/v1/public/catalog`; acepta `q`, `category`, `startDate`, `endDate` (`AAAA-MM-DD`) y `availableOnly`. Para disponibilidad por período deben enviarse ambas fechas; la respuesta se calcula con el motor de disponibilidad del backend.
- El personal de mostrador puede crear alquileres manuales con `POST /api/v1/rentals`, enviando `clientId`, `startDate`, `endDate` y `equipmentIds`. El backend verifica disponibilidad, calcula el total con las tarifas vigentes y marca los equipos como alquilados.
- Para reservar desde el portal, el cliente debe registrarse o iniciar sesión antes de seleccionar fechas. Las solicitudes se envían a `POST /api/v1/customer/pre-reservations` con `startDate`, `endDate` y `equipmentIds`; el cliente se toma de la sesión y el total se calcula en el backend. No se admiten solicitudes públicas sin autenticar.
- El proceso programado marca como `EN_MORA` los alquileres `ACTIVE` cuya fecha pactada de devolución ya pasó; corre cada medianoche de Buenos Aires. Los alquileres en mora siguen figurando en devoluciones, disponibilidad e indicadores de ocupación. El recargo es del 20% del precio diario de cada equipo por día calendario de mora, desde el día siguiente a la fecha pactada, con un tope por equipo igual al subtotal original de alquiler. Se acumula para todos los equipos hasta la última devolución; ese importe final se persiste por separado del total original del alquiler.
- Las migraciones `V9__migration_excel_data.sql` y `V16__import_reconciled_excel_rentals.sql` cargan el inventario, clientes y contratos del Excel. Se conservan los valores y diferencias originales en las tablas `excel_*_import`. Los dos contratos con devolución real y todas las unidades vinculadas se crean como alquileres históricos `COMPLETED`; los otros ocho permanecen en staging, con fechas normalizadas y una razón de conciliación, porque seis no tienen devolución real registrada y dos solicitan unidades no inventariadas. No se crean equipos ficticios ni se cambia el estado del inventario al importar. Los importes de alquiler conservan el valor numérico fuente; los precios de equipos en USD siguen identificados en `excel_equipment_import`, ya que el modelo operativo todavía no admite moneda por precio.
- Cada funcionalidad debe comenzar por una especificación verificable. Usá Spec Kit (`/speckit-specify`, `/speckit-plan`, `/speckit-tasks` y `/speckit-implement`) y revisá la constitución antes de definir reglas o arquitectura.

## Flujo de trabajo con Spec Kit

Guía para trabajar con **Spec Kit** (desarrollo guiado por specs, SDD). Spec Kit cambia seguido: si algo no coincide, revisá `specify --help` o la documentación oficial en https://github.com/github/spec-kit.

### Instalar el CLI

Instalá **todos la misma versión** para que templates y scripts sean iguales. Versión del equipo: `v1.0.7`.

```bash
uv tool install specify-cli --from git+https://github.com/github/spec-kit.git@v1.0.7
specify version
specify check
```

Usá solo el repo oficial `github/spec-kit`. El paquete `specify-cli` de PyPI **no** es el oficial. Requiere Git, Python 3.11+ y `uv`.

> No hace falta correr `specify init`: el repo ya trae `.specify/` y `.github/skills/`. Si usás otro agente distinto a Copilot, ver más abajo.

### Comandos

Los comandos van con guion en esta versión (`/speckit-specify`); en versiones viejas era con punto (`/speckit.specify`). Escribí `/speckit` en el chat (modo Agent) para verlos.

| Orden | Comando | Qué hace |
|---|---|---|
| 1 | `/speckit-constitution` | Define las reglas del proyecto (una vez, acordado entre todos) |
| 2 | `/speckit-specify` | Describís **qué** querés construir. Crea la spec y la rama de la feature |
| 3 | `/speckit-clarify` | El agente pregunta para cerrar ambigüedades (opcional, recomendado) |
| 4 | `/speckit-plan` | Definís el **cómo**: stack, arquitectura, decisiones técnicas |
| 5 | `/speckit-tasks` | Genera la lista de tareas |
| 6 | `/speckit-analyze` | Revisa consistencia entre spec, plan y tareas (opcional) |
| 7 | `/speckit-implement` | Ejecuta las tareas |

Otros comandos: `/speckit-checklist` (checklists de calidad), `/speckit-converge` y `/speckit-taskstoissues` (convierte tareas en issues de GitHub).

Resultado típico en `specs/001-nombre-feature/`:

```text
spec.md          # qué y por qué
plan.md          # cómo
tasks.md         # tareas
research.md, data-model.md, contracts/, quickstart.md, checklists/
```

Consejos: en `/speckit-specify` hablá de **qué** y **para quién**, no de tecnologías; en `/speckit-plan` indicá el stack. Revisá y corregí lo que genera el agente antes de seguir: la spec es la fuente de verdad.

### Si usás un agente distinto a Copilot

Spec Kit genera archivos específicos por agente. El repo trae los de Copilot en `.github/skills/`. Para agregar los de tu agente (Claude Code, Gemini, Cursor, etc.), hacé un commit/stash de tus cambios y corré:

```bash
specify init --here --force --integration claude    # versiones nuevas
specify init --here --force --ai claude             # versiones anteriores
```

Cambiá `claude` por tu agente (`specify init --help` muestra las opciones). Revisá `git status`/`git diff`: debería agregar solo los archivos de tu agente. Si tocó algo de `.specify/` o la constitución que no esperabas, descartalo con `git restore` y consultá al equipo. Commiteá solo lo nuevo en un commit aparte.

### Trabajo en equipo con Git

1. **Una feature = una rama = una carpeta en `specs/`.** `/speckit-specify` crea una rama con formato `003-nombre-feature`.
2. **Antes de crear una spec nueva, `git pull`.** El número se calcula con lo que existe; dos personas a la vez pueden repetir número.
3. Avisen en el grupo quién crea qué feature.
4. Corré plan, tasks e implement estando en la rama de la feature. Si el agente no la encuentra, indicale la carpeta (por ejemplo `specs/002-equipment-kits-crud`).
5. Las specs se revisan por Pull Request, igual que el código. Conviene aprobar `spec.md` y `plan.md` antes de implementar.
6. La constitution la cambia el equipo, no una persona sola: cualquier cambio en `.specify/memory/constitution.md` va por PR.
7. No modifiquen templates, scripts ni skills (`.specify/`, `.github/skills/`) por su cuenta. Si hay que tocarlos, es decisión de equipo y commit aparte.

Flujo sugerido:

```bash
git checkout main && git pull
# /speckit-specify  → crea la rama 00X-feature
# /speckit-clarify, /speckit-plan, /speckit-tasks
git add specs/ && git commit -m "spec: 00X-feature"
git push -u origin 00X-feature
# PR para revisar spec y plan
# /speckit-implement → commits de código en la misma rama
# PR final → merge a main
```

### Qué se sube y qué no

Se suben: `.specify/` (templates, scripts, constitution), `.github/skills/` (comandos de Copilot) y `specs/`.

No se suben (ya en `.gitignore`): `node_modules/`, `backend/target/`, `frontend/.next/`, `frontend/out/`, `*.tsbuildinfo`, `.env` y `.env.*` (menos `.env.example`), config de IDEs y logs.

### Actualizar Spec Kit

No actualicen cada uno por su lado. Una persona propone la versión nueva, el equipo acuerda, actualiza el CLI y refresca el proyecto, revisa el `git diff` y lo sube en un PR aparte. El resto hace `git pull` y alinea su CLI.

```bash
uv tool install specify-cli --force --from git+https://github.com/github/spec-kit.git@vNUEVA
specify init --here --force --integration copilot
```

### Problemas frecuentes

| Problema | Causa probable | Solución |
|---|---|---|
| No aparecen los comandos `/speckit-*` | VS Code/Copilot viejo o no está en modo Agent | Actualizá VS Code/Copilot y usá el chat en modo Agent |
| `.github/skills` no está en el clon | Ignorado o sin `git add` | Revisar `.gitignore`; `git check-ignore -v .specify .github/skills specs` |
| Comandos con otro formato (`.` vs `-`) | Distinta versión del CLI | Alinear versiones del CLI |
| `specify: command not found` | CLI no instalado o `uv` fuera del PATH | Reinstalar y reabrir la terminal |
| El agente no encuentra la feature | Estás en `main` o en otra rama | Cambiá a la rama de la feature |
| Dos specs con el mismo número | Se crearon sin `git pull` | Renombrar carpeta y rama; coordinar |
| Error de scripts | Mezcla de PowerShell y bash | Usar el mismo tipo de script (este repo usa `.ps1`) |
| `init` pisó archivos | Se corrió con `--force` sin revisar | `git restore` y revisar el diff |

> Nota de scripts: este repo usa los scripts de **PowerShell** (`.specify/scripts/powershell/`). En Windows con PowerShell no hay problema; en Linux/macOS necesitás `pwsh` (PowerShell 7) o hacer `init` con `--script sh` (acordándolo antes con el equipo).
