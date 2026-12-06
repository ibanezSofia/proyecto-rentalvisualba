# Quickstart: Rentals Dashboard

## Prerequisites

- Docker Desktop with Docker Compose.
- Java 17+ and Maven for running backend tests.
- Node.js and pnpm for frontend validation.

## Start the real database and application

From the repository root in PowerShell:

```powershell
Copy-Item .env.example .env
docker compose up --build -d
```

Open `http://localhost:3000`, sign in as an administrator configured through `.env`, and visit the Resumen page.

## Validate persistence and summary

Check migration history, demo records, monthly aggregates, and dashboard data against PostgreSQL:

```powershell
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;"
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT status, count(*) FROM rentals GROUP BY status ORDER BY status;"
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT count(DISTINCT r.id) AS rentals, count(DISTINCT ri.id) AS rental_items, count(DISTINCT r.id) FILTER (WHERE r.status = 'ACTIVE') AS active_rentals FROM rentals r LEFT JOIN rental_items ri ON ri.rental_id = r.id;"
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT to_char(months.month, 'YYYY-MM') AS month, COALESCE(SUM(r.total_amount), 0) AS revenue FROM generate_series(date_trunc('month', CURRENT_DATE) - INTERVAL '5 months', date_trunc('month', CURRENT_DATE), INTERVAL '1 month') AS months(month) LEFT JOIN rentals r ON date_trunc('month', r.start_date) = months.month AND r.status <> 'CANCELLED' GROUP BY months.month ORDER BY months.month;"
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT count(*) FILTER (WHERE e.location_status = 'IN_DEPOT' AND e.technical_status = 'OPTIMAL' AND NOT EXISTS (SELECT 1 FROM rental_items ri JOIN rentals r ON r.id = ri.rental_id WHERE ri.equipment_id = e.id AND r.status = 'ACTIVE')) AS available, count(*) AS total FROM equipment e;"
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT e.id, e.name, count(*) AS operation_count FROM rental_items ri JOIN rentals r ON r.id = ri.rental_id JOIN equipment e ON e.id = ri.equipment_id WHERE r.status <> 'CANCELLED' GROUP BY e.id, e.name ORDER BY operation_count DESC, e.name LIMIT 5;"
```

Use the authenticated browser session for `GET http://localhost:8080/api/v1/dashboard/summary`; compare `monthlyRevenue` and `monthlyRevenueChangePercent` with the current/previous month totals, and compare availability, occupancy, and equipment activity with the direct SQL results above. The monthly series must have six rows; an inactive month must appear with zero revenue.

The fixed demo rental IDs can be checked for repeatable startup without relying on names or private customer details:

```powershell
docker compose exec db psql -U postgres -d rental_visual_ba -c "SELECT id, status FROM rentals WHERE id BETWEEN '00000000-0000-0000-0000-000000000301'::uuid AND '00000000-0000-0000-0000-000000000307'::uuid ORDER BY id;"
```

Re-running `docker compose up -d` must leave one row per fixed demo ID; Flyway records each migration once.

## Validate roles

- Send the summary request without a session and expect `401`.
- Send it with a `RECEPCIONISTA` or `TECNICO` session and expect `403`.
- Send it with an `ADMINISTRADOR` session and expect `200` with the documented response shape.

## Run focused project validation

```powershell
Set-Location backend
mvn test
Set-Location ..\frontend
pnpm build
```

Stop containers without deleting the database volume:

```powershell
Set-Location ..
docker compose down
```
