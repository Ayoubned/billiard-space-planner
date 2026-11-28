# AGENTS.md

## Project
Billiard Space Planner (repo root: billiard-space-planner).
- Backend: Spring Boot 3.5.16, Java 21, Maven Wrapper (`.\mvnw.cmd`), PostgreSQL 17 + PostGIS,
  Flyway (schema `planner`, `ddl-auto: validate`), package root `fr.billiardplanner`.
- Frontend: Angular 22, standalone components, Signals, `FormBuilder.nonNullable`, custom SCSS with
  CSS tokens in `styles.scss`, Vitest + jsdom. Angular Material is installed but NOT used.
- Windows + PowerShell. Dev servers run in the user's own terminals.

## Backend conventions (mirror `project` and `floorplan` exactly)
- Hexagonal per slice: `domain` (pure model + repository port), `application` (services),
  `infrastructure.persistence` (JPA entity, JPA repository, adapter), `api` (controller + DTO records).
- UUID primary keys, `Instant` via injectable `Clock` (TimeConfig), `@Version Long version`,
  errors via `GlobalExceptionHandler` as RFC 9457 `ProblemDetail`.
- Dimensions and clearances are integers in millimetres.
- Flyway versions are immutable: never edit an applied migration. Current latest is V6; new ones continue from V7.
  Entities must match the SQL exactly (`ddl-auto: validate`).
- No authentication or multi-tenancy exists. Do not add Spring Security.

## Frontend conventions
- Standalone components, lazy routes in `app.routes.ts`, Signals, services mirroring
  `project.service.ts` / `floor-plan.service.ts`.
- Styling uses tokens from `styles.scss` only (`--color-felt`, `--color-midnight`, `--color-danger`, ...).
  No hardcoded colours. Keep each component SCSS under the 4 kB budget in `angular.json`;
  move shared rules into `styles.scss` instead of duplicating them.

## M5 Equipment Catalogue: decisions already made

- Package `fr.billiardplanner.catalogue` (`domain`, `application`, `infrastructure.persistence`, `api`).
- Tables in schema `planner`: `equipment_categories`, `equipment_products`, `equipment_specifications`, `placement_profiles`.
- Product : specification : placement profile is 1-to-1-to-1.
- Catalogue scope: space planning only. Fields: name, brand, category, outer dimensions, optional playing surface, 4 clearances, `is_custom`. No price, currency, SKU, description, colours, seller or shop/tenant scoping. Do not add any of these without an explicit request.
- Outer length and width are always required (the placement engine needs a footprint). Height and the playing surface are optional and are NULL when unknown. Never estimate dimensions.
- Custom items (`is_custom = true`) can be created, edited and deleted; seeded items (`is_custom = false`) are read-only. Clearance convention: front/back = short ends, left/right = long sides.
- Seed 5 categories (American pool, French billiard / carom, English pool, Snooker, Babyfoot) plus 1-2 reference products each with `is_custom = false`.
- Frontend adds a simple shared header with Projects | Equipment links. No Angular Material.
- Milestone work is split into 5 parts:
  1. Schema / seed / domain / persistence.
  2. Read endpoints.
  3. Write endpoints.
  4. Frontend browse / filter.
  5. Frontend create / edit form.
- Only implement the part named in the task.

## Workflow for milestone parts
1. **Plan first.** Read only the files the task names, post a short plan listing the exact files you
   will create or change, then STOP and wait for approval. (Small UI fixes and one-file changes skip this.)
2. **Implement** the approved plan, nothing more.
3. **Report** (see section 5).

## Development Execution & Testing Policy
Prioritize implementation speed and minimal changes.

### 1. Understand the scope
- Inspect only the files relevant to the task and their direct dependencies.
- Reuse existing components, services and patterns visible in those files.
- Do not explore unrelated components, stylesheets or modules to learn general conventions;
  this file already lists them.
- Expand the investigation only when the implementation reveals a genuine dependency.
- Do not refactor unrelated code.

### 2. Testing strategy
- Do NOT run the entire test suite or a production build automatically after a change.
- Styling, template wiring, simple component updates: review the diff; no build, no tests.
- Isolated logic: run only the relevant targeted tests.
  - Backend: `.\mvnw.cmd test "-Dtest=ClassName"` (wildcards allowed, e.g. `"-Dtest=Equipment*Test"`)
  - Frontend: `npx ng test --no-watch --include "<glob>"`
- Integration tests (Testcontainers) require Docker Desktop running. If Docker is not running,
  do NOT try to start it or its services. Run only the tests that don't need it, say clearly that
  the integration tests were not run, and tell me to start Docker.
- Full suites and `ng build` only for critical changes (database, API contracts, multiple modules)
  or when explicitly asked. The user runs full suites at the end of each milestone part.
- Never fix unrelated pre-existing failures; mention them in the report.
- Use the project's configured scripts. Do not call `npx vitest` directly; Angular's builder is required.

### 3. Command execution
- Prefer direct synchronous commands for short operations.
- Never start `ng serve`, `spring-boot:run`, `npm start`, or any command that does not exit.
- Avoid background terminals, repeated polling, and re-running commands whose results are still valid.
- One relevant check is enough; stop verifying once the acceptance criteria are met.

### 4. Safety rules
- Do not commit, push, delete branches, or run `docker compose down -v` or any command that
  deletes database volumes.
- Never edit `.env`. Do not add `.gitignore` rules without saying so.
- Do not edit an existing Flyway migration; add a new one.
- Before finishing, run `git status --ignored --short` and report any new source file that is
  ignored. (An unanchored `storage/` rule once hid source packages from git.)

### 5. Final response
Briefly report:
- What was implemented.
- Files created or modified.
- Checks performed, and checks skipped. Never claim tests passed unless they were run and passed.
- Assumptions made (especially seed data values and where they came from).
- Remaining issues.

**Core principle:** Inspect narrowly, implement minimally, verify proportionately, and avoid unnecessary waiting.