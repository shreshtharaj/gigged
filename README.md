# Gigged

Gigged MVP in progress: Spring Boot API, React client, and in-memory H2 database. Current slices include accounts, artist profiles, public discovery, collaborator messaging, and admin profile review.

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

Public registration cannot create admin users. To bootstrap the first local admin, set both variables before starting the backend. The password must be at least 16 characters, is BCrypt-hashed, and is never logged. If the email already belongs to a non-admin account, startup fails instead of changing that account's role.

```powershell
$env:GIGGED_ADMIN_EMAIL = 'admin@example.com'
$env:GIGGED_ADMIN_PASSWORD = 'we want to break free 123456789'
mvn spring-boot:run
```

The H2 web console is disabled by default. To enable it for local development, set `H2_CONSOLE_ENABLED=true` in the backend shell before starting Spring Boot, then open `http://localhost:8080/h2-console`. Use JDBC URL `jdbc:h2:mem:gigged`, user `sa`, and a blank password. Do not enable the H2 console in a deployed environment.

Local demo data is enabled by default for this H2 setup. Each fresh backend start seeds approved artists in Bengaluru and Mysuru, varied instruments/styles, and one pending artist profile for admin review. The in-memory database is reset when the backend stops, so the sample catalog returns on each restart. The fixture accounts have random unusable password hashes; use your own ARTIST account to test messaging. Set `GIGGED_DEMO_DATA_ENABLED=false` to disable demo seeding.

Environment variables are scoped to the PowerShell process where they are set. Start Spring Boot from that same terminal if you want the admin bootstrap variables to take effect:

```powershell
$env:GIGGED_ADMIN_EMAIL = 'admin@example.com'
$env:GIGGED_ADMIN_PASSWORD = 'replace-with-a-private-password-of-16-chars-or-more'
$env:GIGGED_DEMO_DATA_ENABLED = 'true'
mvn spring-boot:run
```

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
| GET | `/api/artists` | Public; approved profiles only; supports filters and pagination |
| GET | `/api/artists/{profileId}` | Public; approved profiles only |
| GET/PUT | `/api/artists/me/profile` | ARTIST only |
| GET | `/api/admin/artist-profiles/pending` | ADMIN only |
| PATCH | `/api/admin/artist-profiles/{profileId}/review` | ADMIN only |
| POST | `/api/artist-collaborations` | ARTIST only; starts or resumes a direct thread with an opted-in artist |
| GET | `/api/artist-collaborations` | ARTIST only; own threads |
| GET/POST | `/api/artist-collaborations/{conversationId}/messages` | ARTIST participant only |
| GET | `/api/admin/artist-collaborations/{conversationId}/messages` | ADMIN moderation route |
| GET | `/api/gigs` | Public; open, future gigs only |
| GET | `/api/gigs/{gigId}` | Public |
| GET/POST | `/api/host/gigs` | HOST only |
| PUT/POST | `/api/host/gigs/{gigId}` or `/api/host/gigs/{gigId}/close` | HOST owner only |
| GET | `/api/host/gigs/{gigId}/applications` | HOST owner only |
| PATCH | `/api/host/gigs/{gigId}/applications/{applicationId}?decision=ACCEPTED|DECLINED` | HOST owner only |
| POST | `/api/gigs/{gigId}/applications` | ARTIST only |
| DELETE | `/api/gigs/{gigId}/applications/{applicationId}` | ARTIST application owner only |
| GET/POST | `/api/host/bookings` | HOST |
| PATCH | `/api/host/bookings/{bookingId}?status=...` | HOST booking participant |
| GET | `/api/artist/bookings` | ARTIST |
| PATCH | `/api/artist/bookings/{bookingId}?status=...` | ARTIST booking participant |
| GET/POST/DELETE | `/api/artist/availability?date=YYYY-MM-DD` | ARTIST owner only |
| PUT | `/api/host/bookings/{bookingId}/review` | HOST owner of completed booking |
| GET | `/api/artists/{profileId}/reviews` | Public |
| POST | `/api/reports` | Authenticated |
| GET/PATCH | `/api/admin/reports` and `/api/admin/reports/{reportId}` | ADMIN only |
| GET/POST | `/api/inquiries` | HOST or ARTIST participant |
| GET/POST | `/api/inquiries/{conversationId}/messages` | HOST or ARTIST participant only |

Passwords are hashed with BCrypt. The app uses stateless bearer JWTs; the React client keeps its token in memory and clears it on sign out. H2 is an in-memory database, so account and revoked-token records are lost when the backend stops. Hibernate creates the current schema; Flyway migrations are intentionally deferred until the planned PostgreSQL migration.

Artist profiles remain hidden from public discovery until an admin approves them. Collaborator discovery shows only approved profiles that explicitly opt in. Artist-to-artist direct messages open a private thread immediately; the thread does not create a booking or reserve an event date. Each performer is booked separately in this MVP.

## PostgreSQL profile

The default profile remains H2 with Hibernate schema updates for local development. For PostgreSQL/Flyway validation:

```powershell
docker compose up -d postgres
cd backend
$env:GIGGED_DATABASE_URL = 'jdbc:postgresql://localhost:5432/gigged'
$env:GIGGED_DATABASE_USERNAME = 'gigged'
$env:GIGGED_DATABASE_PASSWORD = 'gigged'
$env:GIGGED_DEMO_DATA_ENABLED = 'false'
$env:SPRING_PROFILES_ACTIVE = 'postgresql'
$env:JAVA_TOOL_OPTIONS = '-Duser.timezone=UTC'
mvn spring-boot:run
```

Production deployments must set `GIGGED_DATABASE_URL`, `GIGGED_DATABASE_USERNAME`, `GIGGED_DATABASE_PASSWORD`, `GIGGED_JWT_SECRET`, and `GIGGED_CORS_ALLOWED_ORIGIN`. Flyway migrations are in [db/migration/](/C:/Users/shres/Desktop/PROJECTS%20%28JAVA%29/Gigged/backend/src/main/resources/db/migration).

Health is available at `/actuator/health`; API documentation is available at `/api/docs/ui`.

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