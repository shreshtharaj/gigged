# Gigged

Req 01 starter implementation: Spring Boot authentication API, React client, and in-memory H2 database.

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 20+

## Run the backend

From the repository root:

```powershell
cd backend
mvn spring-boot:run
```

The API starts at `http://localhost:8080`. If `GIGGED_JWT_SECRET` is not set, the backend generates a random signing key at startup. Tokens then become invalid when the backend restarts. To keep tokens valid across local restarts, set a Base64-encoded key of at least 32 bytes in the shell before starting the backend:

```powershell
$env:GIGGED_JWT_SECRET = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes('replace-with-a-private-local-key-of-at-least-32-bytes'))
mvn spring-boot:run
```

Do not use a development key in a deployed environment. Configure a separate secret through the hosting provider.

The H2 web console is disabled by default. To enable it for local development, set `H2_CONSOLE_ENABLED=true` in the backend shell before starting Spring Boot, then open `http://localhost:8080/h2-console`. Use JDBC URL `jdbc:h2:mem:gigged`, user `sa`, and a blank password. Do not enable the H2 console in a deployed environment.

## Run the frontend

In a second terminal from the repository root:

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` requests to the backend.

## API routes

| Method | Route | Access |
|---|---|---|
| POST | `/api/auth/register` | Public; HOST or ARTIST only |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated |
| POST | `/api/auth/logout` | Authenticated; revokes the bearer token |
| GET | `/api/host/area` | HOST only |
| GET | `/api/artist/area` | ARTIST only |

Passwords are hashed with BCrypt. The app uses stateless bearer JWTs; the React client keeps its token in memory and clears it on sign out. H2 is an in-memory database, so account and revoked-token records are lost when the backend stops. Hibernate creates the current schema; Flyway migrations are intentionally deferred until the planned PostgreSQL migration.

## Code organization

The backend is organized around cross-cutting infrastructure and domain features:

```text
backend/src/main/java/com/gigged/
	config/                 application properties and Spring security setup
	common/api/             shared API error contract and exception handling
	common/error/           reusable API exception type
	identity/auth/          registration, login, JWT authentication, role endpoints
	identity/model/         identity entities and role enum
	identity/repository/    identity persistence interfaces
```

Add future domains (for example `artist`, `gig`, and `booking`) under `com.gigged`, keeping each feature's API/business logic near its own models and repositories. Put only genuinely cross-feature behavior in `common`.

The React app uses feature folders and a small shared layer:

```text
frontend/src/
	app/                    app composition
	features/auth/          auth page, components, hook, API, and styles
	shared/api/              reusable HTTP client
	shared/components/       UI used by multiple features
	styles/                  global reset and design tokens
```

Use PascalCase for React component files, camelCase for hooks and JavaScript utilities, and one feature folder per product domain. Keep API calls out of presentation components and keep feature-specific styles beside their feature.

## Verify

```powershell
cd backend
mvn test
```

```powershell
cd frontend
npm run build
```