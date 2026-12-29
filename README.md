# Gigged

Gigged MVP in progress: Spring Boot API and React client backed by PostgreSQL and Flyway migrations. PostgreSQL is the default and primary database. Current features include accounts, artist profiles and discovery, a unified messages inbox, detailed gig listings and applications, application-derived bookings, a community feed with local media and 24-hour stories, follows, reviews, and moderation.

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 20+
- Docker Desktop with Docker Compose (for the local PostgreSQL database)

## Run the backend

Set a unique local-only database password, then start PostgreSQL and the backend from the repository root:

```powershell
$dbFile = Join-Path (Get-Location) '.env.properties'
if (-not (Test-Path -LiteralPath $dbFile)) {
  $bytes = New-Object byte[] 32
  $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
  $rng.GetBytes($bytes)
  $password = [Convert]::ToBase64String($bytes)
  [System.IO.File]::WriteAllText(
    $dbFile,
    "GIGGED_DATABASE_PASSWORD=$password",
    [Text.Encoding]::ASCII
  )
  $password = $null
  $rng.Dispose()
}
$dbEntry = Get-Content -LiteralPath $dbFile |
  Where-Object { $_ -match '^GIGGED_DATABASE_PASSWORD=' } |
  Select-Object -First 1
if (-not $dbEntry) {
  throw 'GIGGED_DATABASE_PASSWORD was not found in .env.properties.'
}
$env:GIGGED_DATABASE_PASSWORD = $dbEntry.Substring('GIGGED_DATABASE_PASSWORD='.Length)
$mailKeys = @(
  'SPRING_MAIL_HOST',
  'SPRING_MAIL_PORT',
  'SPRING_MAIL_USERNAME',
  'SPRING_MAIL_PASSWORD',
  'SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH',
  'SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE',
  'GIGGED_OTP_EMAIL_FROM'
)
foreach ($key in $mailKeys) {
  $entry = Get-Content -LiteralPath $dbFile |
    Where-Object { $_ -match "^$([regex]::Escape($key))=(.*)$" } |
    Select-Object -First 1
  if ($entry) {
    Set-Item -Path "Env:$key" -Value $entry.Substring($key.Length + 1)
  }
}
$jwtKeyPath = Join-Path $env:LOCALAPPDATA 'Gigged\jwt.secret'
if (-not (Test-Path -LiteralPath $jwtKeyPath)) {
  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $jwtKeyPath) | Out-Null
  $jwtBytes = New-Object byte[] 32
  $jwtRandom = [Security.Cryptography.RandomNumberGenerator]::Create()
  $jwtRandom.GetBytes($jwtBytes)
  [System.IO.File]::WriteAllText($jwtKeyPath, [Convert]::ToBase64String($jwtBytes), [Text.Encoding]::ASCII)
  $jwtRandom.Dispose()
}
$env:GIGGED_JWT_SECRET = (Get-Content -Raw -LiteralPath $jwtKeyPath).Trim()
docker compose up -d postgres
cd backend
$env:JAVA_TOOL_OPTIONS = '-Duser.timezone=UTC'
mvn spring-boot:run
```

The local Compose database uses the `gigged` database and username. The first run creates a random password in the ignored root `.env.properties` file; later runs load that same value so it stays aligned with the persistent database volume. Local SMTP settings in this file are also loaded at each terminal startup, and the VS Code Java launch configuration reads the same file. Keep it local and do not commit its credentials or reuse them in deployed environments. On another computer, create a new local database password, or transfer an existing password only through a private password manager/secure channel if you are also restoring the matching database data. An existing PostgreSQL volume keeps its previously initialized password; changing the environment variable alone does not rotate that stored password. Older commits contained a fixed local-only password, which remains in Git history; never reuse it, and rotate any database password if it was used by a database reachable beyond localhost.

The API starts at `http://localhost:8080`. The startup command saves a randomly generated JWT signing key outside the repository in your local Windows application data directory and reuses it on later backend starts. Access tokens still expire after one hour. If the key file is deleted or replaced, existing tokens become invalid. Do not use this local key in a deployed environment; configure a separate secret through the hosting provider.

When the backend is launched through the VS Code Java debugger without `GIGGED_JWT_SECRET`, it also creates or reuses this same local key file. This keeps sessions valid across debugger restarts instead of issuing tokens with a new temporary key each time.

Public registration cannot create admin users. To bootstrap the first local admin, set both variables before starting the backend. The password must be at least 16 characters, is BCrypt-hashed, and is never logged. If the email already belongs to a non-admin account, startup fails instead of changing that account's role.

```powershell
$env:GIGGED_ADMIN_EMAIL = 'admin@example.com'
$env:GIGGED_ADMIN_PASSWORD = 'we want to break free 123456789'
mvn spring-boot:run
```

Demo data is disabled by default. Set `GIGGED_DEMO_DATA_ENABLED=true` before startup to seed sample profiles; PostgreSQL keeps data across backend restarts.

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

Open `http://localhost:5173`. Vite proxies `/api` requests and public `/media` profile images to the backend.

## API routes

| Method | Route | Access |
|---|---|---|
| POST | `/api/auth/register` | Public; starts OTP verification for HOST or ARTIST signup |
| POST | `/api/auth/login` | Public |
| POST | `/api/auth/otp/login` | Public; sends an OTP to a verified email address or phone number |
| POST | `/api/auth/otp/verify` | Public; verifies a signup or login OTP and returns an access token |
| GET | `/api/auth/me` | Authenticated |
| POST | `/api/auth/logout` | Authenticated; revokes the bearer token |
| GET/PUT | `/api/me/profile` | Authenticated; view or update display name |
| POST | `/api/me/profile/photo` | Authenticated; JPEG/PNG profile photo upload |
| GET | `/api/host/area` | HOST only |
| GET | `/api/artist/area` | ARTIST only |
| GET | `/api/artists` | Public; approved profiles only; supports username/handle, filters and pagination |
| GET | `/api/artists/{profileId}` | Public; approved profiles only |
| GET/PUT | `/api/artists/me/profile` | ARTIST only |
| POST | `/api/artists/me/profile/bio-draft` | ARTIST only; drafts a bio with Gemini |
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
| GET | `/api/artist/applications` | ARTIST application owner only |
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
| POST | `/api/inquiries/applications/{applicationId}` | HOST or ARTIST on the application |
| GET/POST | `/api/inquiries/{conversationId}/messages` | HOST or ARTIST participant only |
| GET/POST | `/api/feed/posts` | Authenticated HOST or ARTIST; posts are visible to signed-in members |
| DELETE | `/api/feed/posts/{postId}` | Post author only |
| GET | `/api/follows/summary` | Authenticated HOST or ARTIST; follower/following counts |
| GET | `/api/follows?direction=FOLLOWERS\|FOLLOWING` | Authenticated HOST or ARTIST; paginated member list |
| POST/DELETE | `/api/follows/{userId}` | Authenticated HOST or ARTIST |

Passwords are hashed with BCrypt. The app uses stateless bearer JWTs; the React client stores the current session in tab-scoped session storage so a page reload preserves sign-in, and clears it on sign out or session expiry. Access tokens still expire after one hour. PostgreSQL is the default database, and Flyway applies versioned schema migrations at startup.

### Email and phone OTP

Signup requires an email and password, and the user chooses email or SMS for verification. A phone number is optional unless SMS verification is selected; phone numbers must use E.164 format (for example, `+14155550123`). Password login remains available. OTP login can use an email address or a phone number that was verified at signup. Email OTP delivery needs SMTP configuration; SMS delivery uses Twilio Verify.

Set these variables in the backend process environment (or in the hosting provider's secret manager). Email OTP requires all four SMTP values and `GIGGED_OTP_EMAIL_FROM`; SMS OTP requires the three Twilio Verify values. Do not commit credentials:

```text
SPRING_MAIL_HOST=<smtp-host>
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=<smtp-username>
SPRING_MAIL_PASSWORD=<smtp-password>
SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true
SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true
GIGGED_OTP_EMAIL_FROM=<verified-sender-address>
TWILIO_ACCOUNT_SID=<twilio-account-sid>
TWILIO_AUTH_TOKEN=<twilio-auth-token>
TWILIO_VERIFY_SERVICE_SID=<twilio-verify-service-sid>
```

The SMTP and Twilio values are only needed for their respective delivery channels. The API expires codes after five minutes, applies a 30-second resend cooldown and limits a destination to five requests per hour. Email challenges allow five verification attempts.

The auth request flow is:

1. `POST /api/auth/register` with `name`, `email`, `password`, `role` (`HOST` or `ARTIST`), and `channel` (`EMAIL` or `SMS`); include `phoneNumber` for SMS. The response includes a `verificationId`.
2. `POST /api/auth/otp/verify` with `verificationId` and the six-digit `code` to activate the account and receive a bearer token.
3. For OTP login, call `POST /api/auth/otp/login` with `channel` and `identifier` (email or verified phone), then verify the returned challenge with `/api/auth/otp/verify`. The existing email/password `/api/auth/login` remains supported.

Artist profiles remain hidden from public discovery until an admin approves them. New artist accounts must create and save an artist profile before entering the feed. Existing artist profiles receive a unique public username derived from their display name during migration; artists can change it in profile settings. The catalogue searches all approved profiles by handle case-insensitively and labels profiles that opt into collaboration as collaborators. Artist-to-artist direct messages open a private thread immediately; the thread does not create a booking or reserve an event date. Each performer is booked separately in this MVP.

Gig and application messages and artist collaboration threads are shown together in the Messages inbox. Hosts can open an applicant's profile or message directly from the application card. Accepting an application creates a `REQUESTED` booking with the artist, event date, city, and quote from the application and gig; the host does not re-enter those details, and the artist still confirms the booking.

Hosts and artists can post updates in the shared feed; hosts can also publish event announcements. Feed uploads accept JPEG/PNG images up to 5 MB and MP4/WebM videos up to 25 MB. Files are validated and saved in the configured media directory, which must be on persistent storage in deployments. Members can follow or unfollow other hosts and artists and filter the feed to followed accounts.

## PostgreSQL database

The `postgresql` profile is activated by default. For local development, start PostgreSQL with Docker Compose as shown above. To connect to a different PostgreSQL instance, configure:

```powershell
cd backend
$env:GIGGED_DATABASE_URL = 'jdbc:postgresql://db-host:5432/gigged'
$env:GIGGED_DATABASE_USERNAME = 'your-database-user'
$env:GIGGED_DATABASE_PASSWORD = 'your-database-password'
$env:JAVA_TOOL_OPTIONS = '-Duser.timezone=UTC'
mvn spring-boot:run
```

Production deployments must set the database connection, `GIGGED_JWT_SECRET`, and `GIGGED_CORS_ALLOWED_ORIGIN`, and provide durable media storage. The production profile expects object storage by default; set `GIGGED_STORAGE_ENABLED=false` only when `GIGGED_MEDIA_DIRECTORY` and `GIGGED_STORY_MEDIA_DIRECTORY` point to durable mounted storage. Flyway migrations are in [db/migration/](backend/src/main/resources/db/migration/).

The root Docker image activates the `production` profile. It requires `GIGGED_DATABASE_URL`, `GIGGED_DATABASE_USERNAME`, `GIGGED_DATABASE_PASSWORD`, and `GIGGED_CORS_ALLOWED_ORIGIN`; it also requires a persistent Base64-encoded `GIGGED_JWT_SECRET` of at least 32 bytes. The app fails to start if required database settings or the JWT secret are missing. Local Maven runs continue to use the default `postgresql` profile.

Health is available at `/actuator/health`; API documentation is available at `/api/docs/ui`.

## Encrypted backups

The production image includes an opt-in daily backup task. When enabled, it dumps PostgreSQL and snapshots the profile-media directory into an encrypted Restic repository stored through rclone. The default schedule is 02:00 UTC; retention keeps the latest snapshot, seven daily snapshots, four weekly snapshots, and three monthly snapshots. Backup errors are logged and cause the scheduled task to fail. The task runs in the application process so it can access the mounted `/data/uploads` volume; keep the service to one replica until distributed backup locking is added.

To use Google Drive:

1. Install rclone on a trusted local machine and create a Google Drive remote named `drive` with your own Google OAuth client. The rclone shared client ID is being retired; do not rely on it. Run `rclone config show` and store its complete output as the Railway secret `GIGGED_BACKUP_RCLONE_CONFIG`. The configuration contains OAuth tokens—never commit or share it.
2. Set these Railway variables:

   ```text
   GIGGED_BACKUP_ENABLED=false
   GIGGED_BACKUP_RCLONE_CONFIG=<private rclone configuration>
   RESTIC_REPOSITORY=rclone:drive:GiggedBackups/gigged-production
   RESTIC_PASSWORD=<a unique, high-entropy password of at least 32 characters>
   GIGGED_BACKUP_CRON=0 0 2 * * *
   ```

   Keep the Restic password in a separate secure location. Without it, the encrypted backups cannot be recovered. The Google account's free storage is shared with Gmail and Photos; when its available quota is exhausted, new backups will fail rather than incur an overage charge.
3. Use the Railway service shell once to initialize the repository by running `/app/ops/backup.sh init`. Then set `GIGGED_BACKUP_ENABLED=true`. The first scheduled run occurs at the next configured time. The media directory must exist; the app initializes it at startup.
4. Verify the first snapshot in Railway logs and perform a restore test before relying on backups. To restore a snapshot into a new directory, run `/app/ops/restore.sh <snapshot-id|latest> /tmp/gigged-restore`. The script refuses to overwrite an existing target. Inspect the restored `gigged.dump` and `data/uploads` tree, restore the dump only into a non-production PostgreSQL database first, and verify profile photos before any production recovery.

Backups are not active until the Railway variables are configured and the repository is initialized. A successful scheduled upload is not a substitute for a restore drill.

## Profile photos and AI bio drafts

Profile photos are limited to JPEG or PNG files up to 5 MB. Before upload, account settings let users reposition and crop a square avatar, zoom, rotate, flip, and adjust brightness. Feed-post photos open the same editor with original, square, Instagram portrait (4:5), and Instagram landscape (1.91:1) crops; Instagram portrait is the default. Story photos default to a 9:16 crop and also offer original and square crops. Video uploads are not edited. Edited images are exported as JPEGs; the backend validates the image, resizes it, stores a normalized JPEG under `GIGGED_MEDIA_DIRECTORY` (default: `backend/uploads` when launched from the backend folder), and serves it from `/media/`.

Feed images and videos are also stored in `GIGGED_MEDIA_DIRECTORY`. Feed images are normalized to JPEG; uploaded video formats are MP4 and WebM. Stories accept the same media types and size limits, are visible to signed-in members, appear in the feed for the author and accounts they follow, and expire after 24 hours. Story media is kept outside the public media directory and served through an authenticated endpoint; its directory defaults to a sibling `story-media` folder and can be set with `GIGGED_STORY_MEDIA_DIRECTORY`. The regular media and story-media directories are ignored by Git. Persist these directories when using local filesystem storage; on Railway, enable the S3-compatible bucket configuration in the deployment guide. Expired story rows/files/objects are cleaned up periodically.

Gemini bio drafting is optional and disabled until a server-side key is configured. Set `GEMINI_API_KEY` in the same shell or hosting environment as the backend; the key is never sent to or stored in the browser. The default model is `gemini-3.5-flash-lite`; override it with `GEMINI_MODEL`. Configure a usage quota for the key in Google AI Studio/Google Cloud. Drafting sends only the artist name, category, city, genres and performance roles to Google. Artists can edit the returned draft before saving it.

```powershell
$env:GEMINI_API_KEY = 'your-private-server-key'
$env:GEMINI_MODEL = 'gemini-3.5-flash-lite'
cd backend
mvn spring-boot:run
```

## Deploy on Railway

The root [Dockerfile](Dockerfile) builds the React frontend and packages it with Spring Boot, so the website, `/api`, and `/media` share one origin. Railway's PostgreSQL service supplies the database; Flyway initializes and updates the schema on startup.

1. Create a Railway project, add a PostgreSQL service, and deploy this GitHub repository as a service using the repository root. Railway uses `railway.json` and the root Dockerfile.
2. Add these variables to the application service, replacing `Postgres` if you named the database service differently:

   ```text
   GIGGED_DATABASE_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
   GIGGED_DATABASE_USERNAME=${{Postgres.PGUSER}}
   GIGGED_DATABASE_PASSWORD=${{Postgres.PGPASSWORD}}
   GIGGED_JWT_SECRET=<a private Base64-encoded key of at least 32 bytes>
   GIGGED_CORS_ALLOWED_ORIGIN=https://${{RAILWAY_PUBLIC_DOMAIN}}
   GIGGED_STORAGE_ENABLED=true
   GIGGED_STORAGE_BUCKET=${{GiggedMedia.BUCKET}}
   GIGGED_STORAGE_ENDPOINT=${{GiggedMedia.ENDPOINT}}
   GIGGED_STORAGE_REGION=${{GiggedMedia.REGION}}
   GIGGED_STORAGE_ACCESS_KEY_ID=${{GiggedMedia.ACCESS_KEY_ID}}
   GIGGED_STORAGE_SECRET_ACCESS_KEY=${{GiggedMedia.SECRET_ACCESS_KEY}}
   ```

   Generate a JWT key locally with `node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"` and paste it directly into Railway's variable editor. Never commit it or share it in chat. Set `GEMINI_API_KEY` there only if you want to enable AI bio drafts.
3. Generate a public domain for the application service. The CORS origin variable above uses Railway's `RAILWAY_PUBLIC_DOMAIN`; alternatively, set it to the exact `https://` URL Railway assigns.
4. Create a Railway bucket named `GiggedMedia`, then link its `BUCKET`, `ENDPOINT`, `REGION`, `ACCESS_KEY_ID`, and `SECRET_ACCESS_KEY` variables to the application service as shown above. Replace `GiggedMedia` in the variable references if you choose another bucket service name. The bucket is private; the application proxies public feed/profile media and authenticated story media through its own endpoints. No application volume is needed for uploads. PostgreSQL persists its own records separately.

Railway routes traffic to the container's `PORT`; health checks use `/actuator/health`. The PostgreSQL connection settings also support Railway's `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, and `PGPASSWORD` variables directly. On the Free plan, the bucket has a 10 GB limit and the included monthly usage credit may be exhausted; services stop until the next cycle if that happens. Uploaded media stored in the bucket is not included in the local-filesystem backup job described above.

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

Backend integration tests start a disposable PostgreSQL 16 Testcontainer and require Docker. They do not use or modify the local Compose database.

```powershell
cd frontend
npm run build
```