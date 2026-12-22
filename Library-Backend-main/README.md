# Library Management System

Full-stack library system with a React/Vite frontend and Spring Boot, MySQL, and JWT backend. This guide covers local setup and production configuration. No deployment is performed by these instructions.

## Requirements

- Java 17 or newer (the Maven Wrapper is included)
- MySQL 8.x
- Node.js and npm compatible with the pinned Vite version

## Local setup

### 1. Create a MySQL database and application account

Create `library_db` and a dedicated MySQL user with privileges limited to that database. Avoid using the MySQL root account for the application.

### 2. Configure the backend

Copy `Library-Backend-main/library-management/.env.example` to `.env` and replace the database password and JWT secret. Spring Boot does not load `.env` files automatically; export the values in your shell, IDE run configuration, or deployment platform.

The JWT secret must be unique and at least 32 bytes for HS256. Generate one with `openssl rand -base64 48` and store it in a secret manager or environment variable. Do not commit `.env` or the generated secret.

For PowerShell, load a local `.env` file before running the backend:

```powershell
Get-Content .env | Where-Object { $_ -match '^[A-Za-z_][A-Za-z0-9_]*=' } | ForEach-Object {
  $name, $value = $_.Split('=', 2)
  Set-Item "Env:$name" $value
}
```

For Bash, use `set -a; source .env; set +a`.

### 3. Start the backend

From `Library-Backend-main/library-management`:

```powershell
.\mvnw.cmd spring-boot:run
```

```bash
./mvnw spring-boot:run
```

The default API port is `8081`; the first run against an empty database applies the Flyway initial schema migration. The health endpoint is `http://localhost:8081/actuator/health`.

### 4. Start the frontend

Copy `Library-Frontend-main/.env.example` to `Library-Frontend-main/.env.local`. Set `VITE_API_BASE_URL` to the backend API origin. Then from `Library-Frontend-main` run:

```bash
npm ci
npm run dev
```

The Vite development server runs at `http://localhost:5173`. The backend's `CORS_ALLOWED_ORIGINS` must include that exact origin.

## Environment variables

### Backend

| Variable | Required | Purpose |
| --- | --- | --- |
| `PORT` | No | HTTP listener port; defaults to `8081`, and honors a hosting provider's injected port. |
| `DB_URL` | Yes | JDBC URL for MySQL, including provider-required TLS options. |
| `DB_USERNAME` | Yes | Dedicated MySQL application user. |
| `DB_PASSWORD` | Yes | MySQL application password. |
| `JWT_SECRET` | Yes | Private HS256 signing key, unique per environment and at least 32 bytes. |
| `JWT_EXPIRATION_MS` | No | JWT lifetime in milliseconds; defaults to `86400000` (24 hours). |
| `CORS_ALLOWED_ORIGINS` | No | Comma-separated exact browser origins; defaults to `http://localhost:5173`. |
| `JPA_DDL_AUTO` | No | Hibernate schema action; defaults to `validate`. Keep `validate` in production. |
| `FLYWAY_BASELINE_ON_MIGRATE` | No | Defaults to `false`; temporarily set to `true` only when baselining the existing schema as described below. |
| `LOG_LEVEL_ROOT` | No | Root log level; defaults to `INFO`. |
| `LOG_LEVEL_APP` | No | Application log level; defaults to `INFO`. |
| `LOG_LEVEL_HIBERNATE_SQL` | No | Hibernate SQL log level; defaults to `WARN`. |
| `LOG_LEVEL_HIBERNATE_BIND` | No | Hibernate bind parameter log level; defaults to `OFF`. Do not enable in production because values can contain sensitive data. |

### Frontend

| Variable | Required | Purpose |
| --- | --- | --- |
| `VITE_API_BASE_URL` | No | Backend API origin; defaults in code to `http://localhost:8081`. Vite embeds it at build time, so set it before building each environment. |

## Database migration strategy

Flyway owns future schema changes. Hibernate is configured with `validate` and will fail startup if the database does not match the entity mappings; it will not silently alter production tables. The checked-in `V1__initial_library_schema.sql` creates the current schema for a new, empty database.

For an existing database created by the prior Hibernate `update` configuration:

1. Take and verify a restorable database backup.
2. Confirm `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` target the intended existing database.
3. Set `FLYWAY_BASELINE_ON_MIGRATE=true` for the first startup only. Flyway records the current schema at version 1 and does **not** execute V1 against existing tables or data. Hibernate then validates the mapped schema.
4. After successful startup, set `FLYWAY_BASELINE_ON_MIGRATE=false` (or remove it). Future versioned SQL migrations run normally.

Do not baseline an empty database; leave the setting false so Flyway applies V1. Review and test every future migration against a database copy before production. Hibernate validation checks mapped tables/columns/types, but it does not replace migration review or a backup/restore plan.

## Production build and run

Build the executable Spring Boot JAR from `Library-Backend-main/library-management`:

```powershell
.\mvnw.cmd clean package
```

```bash
./mvnw clean package
```

Run `target/library-management-0.0.1-SNAPSHOT.jar` with the backend variables configured in the host environment. The app binds to the provider-supplied `PORT`, exposes only the Actuator health endpoint, suppresses SQL and bind-value logging by default, and reports health at `/actuator/health`.

Build the frontend from `Library-Frontend-main` after setting `VITE_API_BASE_URL`:

```bash
npm ci
npm run lint
npm run build
```

Deploy the generated `dist` directory to a static host configured to serve `index.html` as the fallback for client-side routes. Set backend `CORS_ALLOWED_ORIGINS` to the frontend's exact HTTPS origin. Provide database credentials and `JWT_SECRET` through the host's secret/environment settings, not the source tree.

## Verification

Backend tests use the isolated H2 test configuration:

```powershell
.\mvnw.cmd test
```

```bash
./mvnw test
```
