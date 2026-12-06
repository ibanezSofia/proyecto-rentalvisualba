# Guía de Spec Kit para el equipo

Guía para que todos trabajemos con **Spec Kit** (desarrollo guiado por specs, SDD) en este repositorio.

> Spec Kit cambia seguido. Si algo de esta guía no coincide con lo que ves, revisá `specify --help`, `specify init --help` o la documentación oficial: https://github.com/github/spec-kit

---

## 1. Requisitos

- **Git** (en Windows, Git Bash)
- **Python 3.11+**
- **uv** (gestor de paquetes de Python): https://docs.astral.sh/uv/
- **VS Code** actualizado, con **GitHub Copilot** y **Copilot Chat** (o el agente que uses, ver sección 6)

---

## 2. Instalar el CLI `specify`

Instalá **todos la misma versión** para que templates y scripts sean iguales.

Versión del equipo: `v1.0.7` *(Lo instale cerca del 15/9, por las dudas usemos la misma versión)*

```bash
uv tool install specify-cli --from git+https://github.com/github/spec-kit.git@v1.0.7
specify version
specify check
```

Usá solo el repo oficial `github/spec-kit`. El paquete `specify-cli` de PyPI **no** es el oficial.

---

## 3. Primeros pasos después de clonar

```bash
cd ~/Desktop (o escritorio)
git clone https://github.com/JuanMaldonado1/proyecto-rentalvisualba.git
cd proyecto-rentalvisualba
code .
```

1. Abre **la carpeta raíz del repo** en VS Code (no una subcarpeta).
2. Reiniciá VS Code si ya lo tenías abierto.
3. Escribe Copilot Chat/Agente que utilices `(ver sección 6)`, y escribí `/speckit`. Deberían aparecer los comandos.

Si no aparecen, andá a la sección 5.

> **No hace falta correr `specify init`** si el repo ya tiene `.specify/` y `.github/skills/`. Ya viene todo en el clon.

---

## 4. Qué se sube a Git y qué no

### Se SUBE

| Carpeta / archivo | Para qué sirve |
|---|---|
| `.specify/` | Templates, scripts, workflows y la constitution (`.specify/memory/constitution.md`) |
| `.github/skills/speckit-*/` | Los comandos de Spec Kit para Copilot (cada uno es un `SKILL.md`) |
| `specs/` | Specs, planes, tareas y contratos de cada feature |

### NO se sube

Spec Kit ya trae su propio `.specify/.gitignore`, que ignora estado local:

- `feature.json`: puntero a la feature actual. Cada uno tiene el suyo, se regenera solo.
- `extensions/*/local-config.yml`: configuración local de extensiones.

Además, el `.gitignore` de la raíz del proyecto tiene que ignorar:

```gitignore
node_modules/
backend/target/
frontend/.next/
frontend/out/
*.tsbuildinfo
.env
.env.*
!.env.example
.idea/
.vscode/*
!.vscode/settings.json
*.iml
.DS_Store
Thumbs.db
*.log
```

### Error típico: que el `.gitignore` esconda Spec Kit

Verificá que no tenga reglas como `.specify/`, `.github/`, `specs/` o `.*`. Para comprobarlo:

```bash
git check-ignore -v .specify .github/skills specs
```

Si imprime algo, esa carpeta está ignorada y no llega al resto del equipo.

### Saltos de línea (Windows)

Los warnings de `LF will be replaced by CRLF` son inofensivos. Para evitar diffs raros, el repo tiene un `.gitattributes`:

```gitattributes
* text=auto
*.sh text eol=lf
*.ps1 text eol=crlf
```

---

## 5. Si no te aparecen los comandos

Probá en este orden:

1. `git pull` y verificá que existan los archivos:
   ```bash
   git ls-files .github/skills .specify | head
   ```
2. Abrí la carpeta **raíz** del repo en VS Code y reiniciá VS Code.
3. Actualizá VS Code y la extensión de Copilot Chat. Las skills dependen de la versión.
4. Usá el chat en **modo Agent**.
5. Revisá en los ajustes de VS Code si hay una opción de *agent skills* desactivada (el nombre exacto cambia según la versión).
6. Si sigue sin funcionar, avisale al equipo con el resultado del paso 1 y tu versión de VS Code.

---

## 6. Si usás un agente distinto a Copilot

Spec Kit genera archivos **específicos para cada agente**. Si el repo se inicializó con Copilot y vos usás otro (Claude Code, Gemini, Cursor, etc.), necesitás agregar los archivos de tu agente:

```bash
# Antes: commit o stash de tus cambios
specify init --here --force --integration claude    # versiones nuevas
specify init --here --force --ai claude             # versiones anteriores
```

Cambiá `claude` por tu agente (`specify init --help` muestra las opciones). Después:

1. Revisá `git status` y `git diff`. Debería agregar solo los archivos de tu agente.
2. Si cambió algo de `.specify/` o la constitution que no esperabas, **descartalo** con `git restore` y consultá al equipo.
3. Commiteá solo lo nuevo de tu agente, en un commit aparte:
   ```bash
   git add <carpeta-de-tu-agente>
   git commit -m "chore: agrega comandos de Spec Kit para <agente>"
   ```

---

## 7. Flujo de trabajo

Los comandos se escriben con guion en esta versión: `/speckit-specify`. En versiones anteriores eran con punto (`/speckit.specify`). Escribí `/speckit` y fijate cómo aparecen.

| Orden | Comando | Qué hace |
|---|---|---|
| 1 | `/speckit-constitution` | Define las reglas del proyecto (una vez, acordado entre todos) |
| 2 | `/speckit-specify` | Describís **qué** querés construir. Crea la spec y la rama de la feature |
| 3 | `/speckit-clarify` | El agente pregunta para cerrar ambigüedades (opcional, recomendado) |
| 4 | `/speckit-plan` | Definís el **cómo**: stack, arquitectura, decisiones técnicas |
| 5 | `/speckit-tasks` | Genera la lista de tareas |
| 6 | `/speckit-analyze` | Revisa consistencia entre spec, plan y tareas (opcional) |
| 7 | `/speckit-implement` | Ejecuta las tareas |

Otros comandos disponibles: `/speckit-checklist` (checklists de calidad), `/speckit-converge` y `/speckit-taskstoissues` (convierte las tareas en issues de GitHub). Leé la descripción de cada uno antes de usarlo por primera vez.

Resultado típico en `specs/001-nombre-feature/`:

```
spec.md          # qué y por qué
plan.md          # cómo
tasks.md         # tareas
research.md, data-model.md, contracts/, quickstart.md, checklists/
```

### Consejos

- En `/speckit-specify`: hablá de **qué** y **para quién**, no de tecnologías.
- En `/speckit-plan`: acá sí indicá el stack.
- Revisá y corregí lo que genera el agente antes de pasar al siguiente paso. La spec es la fuente de verdad.

---

## 8. Trabajo en equipo con Git

1. **Una feature = una rama = una carpeta en `specs/`.** `/speckit-specify` crea una rama con formato `003-nombre-feature`.
2. **Antes de crear una spec nueva, `git pull`.** El número se calcula con lo que existe; dos personas creando a la vez pueden terminar con el mismo número.
3. **Avisen en el grupo** quién crea qué feature.
4. **Corré plan, tasks e implement estando en la rama de la feature.** Spec Kit ubica la feature actual con ese contexto. Si clonás y querés seguir una feature existente, hacé `git checkout <rama-de-la-feature>`. Si el agente no la encuentra, indicale la carpeta (por ejemplo `specs/002-equipment-kits-crud`).
5. **Las specs se revisan por Pull Request**, igual que el código. Conviene aprobar `spec.md` y `plan.md` antes de implementar.
6. **La constitution la cambia el equipo, no una persona sola.** Cualquier cambio en `.specify/memory/constitution.md` va por PR.
7. **No modifiquen templates, scripts ni skills** (`.specify/`, `.github/skills/`) por su cuenta. Si hay que tocarlos, es una decisión de equipo y un commit aparte.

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

---

## 9. Windows, Linux y macOS

Spec Kit trae scripts `.sh` y `.ps1` (se elige con `--script sh` o `--script ps` al hacer `init`). En este repo están los de **PowerShell** (`.specify/scripts/powershell/`).

- Quien use Windows con PowerShell no tiene problema.
- Quien use Linux o macOS necesita `pwsh` (PowerShell 7) instalado, o hacer `init` con `--script sh` y commitear esos scripts, **acordándolo antes con el equipo**.
- Lo ideal es que todos usen el mismo tipo de script.

---

## 10. Actualizar Spec Kit

No actualicen cada uno por su lado:

1. Una persona propone subir de versión y el equipo lo acuerda.
2. Actualiza el CLI y refresca el proyecto:
   ```bash
   uv tool install specify-cli --force --from git+https://github.com/github/spec-kit.git@vNUEVA
   specify init --here --force --integration copilot
   ```
3. Revisa `git diff` (que no pise la constitution ni personalizaciones) y lo sube en un PR aparte.
4. El resto hace `git pull` y actualiza su CLI a la misma versión.

---

## 11. Problemas frecuentes

| Problema | Causa probable | Solución |
|---|---|---|
| No aparecen los comandos `/speckit-*` | Versión vieja de VS Code o Copilot, o no está en modo Agent | Secciones 3 y 5 |
| `.github/skills` no está en el clon | Ignorado por `.gitignore` o sin `git add` | Sección 4 |
| Aparecen con otro formato (`.` vs `-`) | Distinta versión del CLI | Alinear versiones |
| `specify: command not found` | CLI no instalado o `uv` fuera del PATH | Sección 2 y reabrir la terminal |
| El agente no encuentra la feature | Estás en `main` o en otra rama | Cambiá a la rama de la feature |
| Dos specs con el mismo número | Se crearon sin `git pull` | Renombrar una carpeta y su rama; coordinar |
| Error de scripts | Mezcla de PowerShell y bash | Sección 9 |
| `init` pisó archivos | Se corrió con `--force` sin revisar | `git restore` y revisar el diff |

---

## 12. Checklist de quien sube el proyecto

- [ ] El `.gitignore` de la raíz no ignora `.specify/`, `.github/skills/` ni `specs/`.
- [ ] `git ls-files` no muestra `node_modules`, `target/`, `.env` ni `*.tsbuildinfo`.
- [ ] Revisé que `application.yml` y `.env.example` no tengan contraseñas ni secretos reales.
- [ ] Hice push y probé un clon en otra carpeta: aparecen los comandos `/speckit`.
- [ ] Completé en esta guía la versión de Spec Kit (`specify version`).
- [ ] Avisé al equipo qué agente y qué tipo de scripts usamos.
- [ ] Acordamos entre todos la constitution.

---

## Rental Visual BA

Sistema de alquiler de equipamiento audiovisual con un catálogo para clientes y un backoffice para la operación interna. La constitución del proyecto, con las reglas completas de arquitectura y negocio, está en [`.specify/memory/constitution.md`](.specify/memory/constitution.md).

## Stack

- **Backend:** Java 17, Spring Boot 3, Spring Data JPA y PostgreSQL.
- **Frontend:** Next.js (App Router), React 19, TypeScript estricto y Tailwind CSS.
- **Migraciones de base de datos:** Flyway.

## Estructura

```text
backend/
  src/main/java/com/rentalvisualba/  # API organizada por dominio
  src/main/resources/db/migration/   # migraciones Flyway
frontend/
  app/          # rutas y layouts del catálogo y backoffice
  components/   # componentes cliente, admin y UI compartida
  lib/          # API, tipos, estado y utilidades
specs/          # especificaciones, planes y tareas de funcionalidades
.specify/       # constitución y herramientas de Spec Kit
```

## Interfaz y reglas para contribuir

- La interfaz existente en `frontend/` es la referencia visual entregada por v0. Antes de crear o rediseñar pantallas, revisá las rutas y componentes existentes; conservá la identidad, composición, tipografías y estilos. El trabajo visual debe enfocarse en modularizar, conectar datos y hacer funcionar formularios y acciones.
- En el backend, mantené el flujo **Controller → Service → Repository**. Las APIs reciben y devuelven DTOs validados; no expongas entidades JPA.
- Para inventario, mantené separados **ubicación física** y **estado técnico**. Un equipo solo se puede reservar si está **En Depósito + Óptimo** y no tiene otra reserva que se solape con las fechas pedidas.
- El catálogo público consulta `GET /api/v1/public/catalog`; acepta `q`, `category`, `startDate`, `endDate` (`AAAA-MM-DD`) y `availableOnly`. Para disponibilidad por período deben enviarse ambas fechas; la respuesta se calcula con el motor de disponibilidad del backend.
- El personal de mostrador puede crear alquileres manuales con `POST /api/v1/rentals`, enviando `clientId`, `startDate`, `endDate` y `equipmentIds`. El backend verifica disponibilidad, calcula el total con las tarifas vigentes y marca los equipos como alquilados.
- Para reservar desde el portal, el cliente debe registrarse o iniciar sesión antes de seleccionar fechas. Las solicitudes se envían a `POST /api/v1/customer/pre-reservations` con `startDate`, `endDate` y `equipmentIds`; el cliente se toma de la sesión y el total se calcula en el backend. No se admiten solicitudes públicas sin autenticar.
- El proceso programado marca como `EN_MORA` los alquileres `ACTIVE` cuya fecha pactada de devolución ya pasó; corre cada medianoche de Buenos Aires. Los alquileres en mora siguen figurando en devoluciones, disponibilidad e indicadores de ocupación. El recargo es del 20% del precio diario de cada equipo por día calendario de mora, desde el día siguiente a la fecha pactada, con un tope por equipo igual al subtotal original de alquiler. Se acumula para todos los equipos hasta la última devolución; ese importe final se persiste por separado del total original del alquiler.
- Las migraciones `V9__migration_excel_data.sql` y `V16__import_reconciled_excel_rentals.sql` cargan el inventario, clientes y contratos del Excel. Se conservan los valores y diferencias originales en las tablas `excel_*_import`. Los dos contratos con devolución real y todas las unidades vinculadas se crean como alquileres históricos `COMPLETED`; los otros ocho permanecen en staging, con fechas normalizadas y una razón de conciliación, porque seis no tienen devolución real registrada y dos solicitan unidades no inventariadas. No se crean equipos ficticios ni se cambia el estado del inventario al importar. Los importes de alquiler conservan el valor numérico fuente; los precios de equipos en USD siguen identificados en `excel_equipment_import`, ya que el modelo operativo todavía no admite moneda por precio.
- Cada funcionalidad debe comenzar por una especificación verificable. Usá Spec Kit (`/speckit-specify`, `/speckit-plan`, `/speckit-tasks` y `/speckit-implement`) y revisá la constitución antes de definir reglas o arquitectura.

## Ejecutar el proyecto con Docker

Instalá Docker Desktop y asegurate de que Docker Compose esté disponible. Desde la raíz del repositorio, creá el archivo local de variables y cambiá las contraseñas de ejemplo:

```powershell
Copy-Item .env.example .env
```

Editá `.env` antes de iniciar. `INITIAL_ADMIN_EMAIL` y `INITIAL_ADMIN_PASSWORD` crean un administrador si ese correo todavía no existe; no cambian la contraseña de cuentas existentes. Compose lee `.env`, no `.env.example`.
El puerto publicado por defecto para PostgreSQL es `5433`, para evitar conflictos con instalaciones locales que usan `5432`. Podés cambiar `POSTGRES_PORT` en `.env` si necesitás otro.
El portal de clientes usa la cookie independiente `CUSTOMER_SESSION`; para despliegues HTTPS configurá `CUSTOMER_SESSION_COOKIE_SECURE=true` y `SESSION_COOKIE_SECURE=true`. La duración de la sesión de cliente es de 30 días por defecto (`CUSTOMER_SESSION_LIFETIME=PT720H`).

Levantá PostgreSQL, el backend y el frontend:

```powershell
docker compose up --build
```

La base de datos conserva sus datos en el volumen `postgres_data`; Flyway aplica las migraciones automáticamente al iniciar el backend. Abrí `http://localhost:3000`; el backend queda disponible en `http://localhost:8080`.

Para ejecutar los servicios en segundo plano:

```powershell
docker compose up --build -d
```

Para detenerlos sin borrar los datos:

```powershell
docker compose down
```

Para eliminar también los datos persistidos, ejecutá `docker compose down -v`.

## Ejecución local sin Docker

Instalá Java 17 o superior, Maven, Node.js, pnpm y PostgreSQL. Creá una base llamada `rental_visual_ba`; el backend aplica las migraciones Flyway al iniciar. Configurá las variables de conexión y, opcionalmente, las del administrador inicial en el entorno del backend (Spring Boot no carga archivos `.env` automáticamente):

```text
DATABASE_URL=jdbc:postgresql://localhost:5432/rental_visual_ba
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=tu-clave-localgot
INITIAL_ADMIN_EMAIL=admin@example.com
INITIAL_ADMIN_PASSWORD=tu-clave-local
INITIAL_ADMIN_NAME=Administrador
```

Iniciá el backend con `cd backend; mvn spring-boot:run` y el frontend con `cd frontend; pnpm install; pnpm dev`. Abrí `http://localhost:3000`.
