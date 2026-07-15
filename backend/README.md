# Archery Backend v1

Spring Boot backend for the archery club platform, complete for the agreed v1 scope.

## Stack

- Java 21
- Spring Boot 3.x
- Maven
- Spring Web
- Spring Security
- Spring Data JPA
- MySQL
- Flyway
- Validation

## Project Structure

```text
src/main/java/com/club/archery
├─ auth
├─ championship
├─ classschedule
├─ common
├─ config
├─ member
├─ reservation
└─ security
```

This backend includes:

- JWT-based authentication with access-token and refresh-token flows
- member registration, approval, login, refresh, logout, and profile endpoints
- class scheduling and enrollment workflows
- target reservation availability, request, review, and cancellation workflows
- palmares administration, participation notices, and results workflows
- JPA repositories and Flyway-managed schema/seeds
- local Docker Compose support and a lightweight Dockerfile

Backend v1 is complete for the currently agreed product scope. Anything not listed here should be treated as future work, not as partially implemented v1 behavior.

## Local Setup

### Preferred for the full project: root Docker Compose

The repository root now includes `compose.yaml` for the full local stack:

- MySQL
- backend
- frontend web

From the repository root:

```bash
cp .env.example .env
docker compose up --build
```

Frontend traffic at `http://localhost:4200` proxies `/api` to the backend container.

### Preferred: Docker Compose

Verification status in this environment:

- Verified: `docker compose config` static validation succeeded for `compose.yaml`.
- Not verified here: `docker compose up --build`, because the Docker daemon was unavailable in this environment.

`backend/compose.yaml` still provides a backend-only local MySQL + backend stack wired for work scoped just to `backend/`.

1. From `backend/`, copy the example environment file:

```bash
cp .env.example .env
```

PowerShell equivalent:

```powershell
Copy-Item .env.example .env
```

2. Review `.env` before you start anything.
   The copied example uses local-only placeholder credentials and a non-real JWT secret on purpose.
   Replace at least `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, and `APP_SECURITY_JWT_SECRET` with your own local values.
   Compose now fails early if those sensitive variables are missing, and the application fails fast if the JWT secret is still the documented placeholder.

3. Start the stack:

```bash
docker compose up --build
```

This requires a working Docker daemon, not only the Docker CLI.

4. Reach the services at:

- backend: `http://localhost:8080`
- mysql: `localhost:3306`

5. Stop everything:

```bash
docker compose down
```

6. Remove containers plus the local MySQL volume if you want a clean reset:

```bash
docker compose down -v
```

### Run the backend against Compose-managed MySQL from the host

This host-run option is now verified in this environment for the Maven test path (`mvn test`), but not for a full live startup against Docker-managed MySQL.

If you want MySQL in Docker but the Spring Boot app on your machine instead of inside Compose:

1. Start only MySQL:

```bash
docker compose up -d mysql
```

2. Provide the same variables from `.env` to your shell or IDE. The application now supports either a full `DB_URL` or split database settings, but `DB_USERNAME`, `DB_PASSWORD`, and `APP_SECURITY_JWT_SECRET` are intentionally no longer committed with runtime fallbacks:

```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=archery_club
export DB_USERNAME=local_app_user
export DB_PASSWORD=replace-with-a-local-db-password
export APP_SECURITY_JWT_SECRET=replace-with-a-real-local-secret
```

3. Run the backend with Maven:

```bash
mvn spring-boot:run
```

Or build the jar:

```bash
mvn clean package
```

### Maven Wrapper status

This repository still does **not** include Maven Wrapper files.

That omission is still intentional: the repository does not yet include committed Maven Wrapper files.

Generate and commit the real wrapper files from `backend/` when you want wrapper-based local execution:

```bash
mvn -N wrapper:wrapper
```

Expected generated files:

- `mvnw`
- `mvnw.cmd`
- `.mvn/wrapper/maven-wrapper.properties`
- `.mvn/wrapper/maven-wrapper.jar`

## Notes

- Security is stateless and validates JWT bearer access tokens for protected routes.
- `GET /api/v1/admin/member-requests/pending`, `POST /api/v1/admin/member-requests/{memberId}/approve`, and `POST /api/v1/admin/member-requests/{memberId}/reject` now require `ROLE_ADMIN`.
- `GET /api/v1/members/me` and `PUT /api/v1/members/me` require a valid JWT bearer token.
- `GET /api/v1/members/{id}` remains available only to `ROLE_ADMIN` because it exposes sensitive profile data.
- `/api/v1/auth/register` persists a pending member request, normalizes duplicate email/DNI conflicts to `409 Conflict`, and does not issue tokens.
- `/api/v1/auth/login` authenticates only `ACTIVE` members against the persisted member record and encoded password, then returns an access token plus a persisted refresh token.
- `/api/v1/auth/refresh` validates the persisted refresh token, rotates it, and returns a fresh access token plus replacement refresh token.
- `/api/v1/auth/logout` revokes the submitted refresh token and returns `204 No Content`.
- Any route not explicitly listed in `SecurityConfig` is now denied by default (`anyRequest().denyAll()`), so new endpoints must be intentionally opened or protected.
- The backend can now resolve datasource settings either from a full `DB_URL` or from split `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_OPTIONS` variables, which keeps Docker Compose and host-based startup aligned.
- Sensitive local configuration no longer ships with runtime fallback credentials in `application.yml` or `compose.yaml`; copy `.env.example`, keep those values local-only, and do not reuse them outside dev.
- Class cancellation currently updates confirmed students in the app/web immediately, but email delivery is not live yet; the default notification provider is `log`, which only records the composed notice in backend logs. `brevo` is reserved for the future real integration and should not be enabled yet.
- Route protection now covers classes, reservations, and palmares endpoints so privileged writes are no longer publicly reachable.
- Flyway seeds the initial security roles, the four reservable targets, and one initial application admin account.
- Target reservations now use the real backend workflow: exactly four seeded targets, reservation by date plus `MORNING`/`AFTERNOON`, student requests requiring monitor/admin approval, and direct booking for monitors/admins.

## Member Registration and Approval API

### Register a member request

- `POST /api/v1/auth/register`
- Creates a pending member account with the functional role derived from `memberType`.
- Returns `202 Accepted` with the created member id, normalized email, current account status, assigned role names, and a message explaining that administrator approval is still required before login.
- Returns `409 Conflict` for duplicate email/DNI submissions, including DB-level race conflicts caught by unique constraints.

### Login with email and password

- `POST /api/v1/auth/login`
- Requires an `ACTIVE` member account.
- Validates the persisted password hash.
- Returns `200 OK` with:
  - `accessToken`
  - `refreshToken`
  - `tokenType` (`Bearer`)
  - `expiresIn`
  - `accountStatus`
  - `message`
- Returns `401 Unauthorized` for invalid credentials.
- Returns `403 Forbidden` for `PENDING_APPROVAL`, `REJECTED`, or `DISABLED` accounts.

### Refresh an access token

- `POST /api/v1/auth/refresh`
- Requires a persisted, non-revoked, non-expired refresh token.
- Returns `200 OK` with a new `accessToken`, a rotated `refreshToken`, `tokenType`, `expiresIn`, `accountStatus`, and `message`.
- Returns `401 Unauthorized` for invalid or expired refresh tokens.

### Logout and revoke a refresh token

- `POST /api/v1/auth/logout`
- Accepts the refresh token in the request body.
- Revokes the active refresh token if it exists and always returns `204 No Content`.

### Review pending member requests

- `GET /api/v1/admin/member-requests/pending`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_ADMIN`.
- Returns pending requests ordered by creation time.

### Approve a pending request

- `POST /api/v1/admin/member-requests/{memberId}/approve`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_ADMIN`.
- Moves the member to `ACTIVE` and returns the updated status plus approval timestamp.

### Reject a pending request

- `POST /api/v1/admin/member-requests/{memberId}/reject`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_ADMIN`.
- Moves the member to `REJECTED` and returns the updated status.

## Current Backend Scope Notes

- Backend v1 is complete for the following delivered scope:
  - classes listing requires authentication
  - class publish/manage actions require `ROLE_MONITOR` or `ROLE_ADMIN`
  - pending class enrollment review requires `ROLE_MONITOR` or `ROLE_ADMIN`
  - class enrollment requires `ROLE_STUDENT`
  - enrollment confirmation/rejection requires `ROLE_MONITOR` or `ROLE_ADMIN`
  - reservation creation and availability require authentication
  - pending reservation review plus approve/reject require `ROLE_MONITOR` or `ROLE_ADMIN`
  - reservation cancel requires the reservation owner, `ROLE_MONITOR`, or `ROLE_ADMIN`
- palmares listing, detail, results, and participation notices require authentication

### Explicitly deferred beyond v1

- class capacity limits, waitlists, and attendance tracking
- reservation pricing, payments, and multi-target booking flows
- palmares ingestion/sync from external providers
- broader member self-service editing for admin-controlled identity/security fields
- committed Maven Wrapper files

### Admin palmares setup flow for clean deployments

- Log in with the seeded application admin account created by Flyway.
- Create each palmares entry through `POST /api/v1/admin/palmares`.
- Publish or correct member results through `PUT /api/v1/admin/palmares/{palmaresId}/results/{memberId}`.
- Once a palmares entry exists, members can use the existing authenticated list/detail/results/participation-notice endpoints directly.

## Class Schedule API

### Publish a class session

- `POST /api/v1/classes`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_MONITOR` or `ROLE_ADMIN`.
- Request body:

```json
{
  "classDate": "2026-06-24",
  "timeSlot": "MORNING",
  "bowType": "RECURVE",
  "bowCategory": "OLYMPIC",
  "notes": "Intro class"
}
```

### Review pending class enrollments

- `GET /api/v1/classes/pending-enrollments`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_MONITOR` or `ROLE_ADMIN`.
- Returns requested enrollments ordered for monitor/admin review.

### Enroll in a class session

- `POST /api/v1/classes/{id}/enrollments`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_STUDENT`.
- Creates a `REQUESTED` enrollment for monitor/admin review.
- Rejects duplicate enrollment for the same student and class session with `409 Conflict`.

### Confirm or reject a pending enrollment

- `POST /api/v1/classes/{id}/enrollments/{enrollmentId}/confirm`
- `POST /api/v1/classes/{id}/enrollments/{enrollmentId}/reject`
- Require `Authorization: Bearer <accessToken>` for `ROLE_MONITOR` or `ROLE_ADMIN`.
- Only `REQUESTED` enrollments can transition; repeated decisions return `409 Conflict`.
- There is intentionally no class capacity limit in v1.

### Class error contract

- `404 Not Found`: missing class session or enrollment
- `403 Forbidden`: class action not allowed for the current actor
- `409 Conflict`: duplicate enrollment, duplicate class slot, or invalid enrollment/class state

## Palmares API

### List palmares entries

- `GET /api/v1/palmares`
- Requires authentication.
- Optional query params:
  - `q`: case-insensitive search by name, location, modality, or environment type
  - `active`: filter by active state

### Create a palmares entry

- `POST /api/v1/admin/palmares`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_ADMIN`.
- Request body:

```json
{
  "name": "National Open",
  "modality": "TARGET",
  "environmentType": "OUTDOOR",
  "location": "Madrid",
  "startDate": "2026-07-10",
  "endDate": "2026-07-12",
  "externalUrl": "https://example.com/events/national-open",
  "active": true
}
```

- The backend stores admin-created palmares entries with `sourceType = MANUAL`.
- Returns `409 Conflict` if the date range is invalid.

### Read a palmares entry

- `GET /api/v1/palmares/{id}`
- Requires authentication.
- Returns palmares metadata plus participation-notice counters for the current member context.

### Create a participation notice

- `POST /api/v1/palmares/{id}/participation-notices`
- Requires authentication.
- Request body:

```json
{
  "notes": "I plan to attend with recurve equipment."
}
```

- Allows one notice per member and palmares entry.
- Returns `409 Conflict` if the member already submitted a notice or the championship is inactive.

### List palmares results

- `GET /api/v1/palmares/results`
- Requires authentication.
- Optional query params:
  - `palmaresId`
  - `memberId`
- Returns stored result rows with palmares and member context.

### Create or update a palmares result

- `PUT /api/v1/admin/palmares/{palmaresId}/results/{memberId}`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_ADMIN`.
- Request body:

```json
{
  "rankingPosition": 1,
  "score": 640,
  "wonChampionship": true,
  "notes": "Gold medal"
}
```

- Creates the result row if it does not exist yet.
- Updates the same palmares/member result row if it already exists.
- Returns `404 Not Found` when the palmares entry or member does not exist.

## Target Reservation API

### Business interpretation implemented

- The backend seeds exactly four active reservable targets via Flyway.
- Reservations are always scoped by `reservationDate` plus `timeSlot` (`MORNING` or `AFTERNOON`).
- Members request a reservation by date and slot only; the backend automatically assigns one available active target.
- Students can keep at most one active reservation per ISO week, interpreted as Monday-Sunday. Only `PENDING` and `APPROVED` reservations consume that quota; `REJECTED` and `CANCELLED` do not.
- Students create `PENDING` requests that must later be approved or rejected by a monitor/admin.
- Monitors and admins create reservations directly as `APPROVED`.
- Availability is capacity-based: if all four active targets are already occupied for a date and slot, the backend rejects new reservations for that slot.
- A target cannot have two active reservations for the same date and slot, and the database uniqueness rule is scoped to those active statuses only.

### Check availability

- `GET /api/v1/reservations/availability?date=2026-06-24`
- Optional `timeSlot` query parameter narrows the response to one slot; without it, the backend returns both `MORNING` and `AFTERNOON` availability snapshots for that date.
- Each availability snapshot reports total capacity, reserved count, available count, and whether the slot still has capacity.
- Requires authentication.

### Create a reservation

- `POST /api/v1/reservations`
- Requires authentication.
- Request body:

```json
{
  "reservationDate": "2026-06-24",
  "timeSlot": "MORNING",
  "notes": "Need lane practice"
}
```

- Students receive a `PENDING` reservation.
- Monitors/admins receive an `APPROVED` reservation immediately.
- The response still includes the assigned `targetId` / `targetCode`, but callers do not choose them.
- Returns `409 Conflict` if the weekly student quota is exceeded, slot capacity is exhausted, or the reservation state transition is invalid.

### Review pending reservations

- `GET /api/v1/reservations/pending`
- Requires `ROLE_MONITOR` or `ROLE_ADMIN`.

### Approve a pending reservation

- `POST /api/v1/reservations/{id}/approve`
- Requires `ROLE_MONITOR` or `ROLE_ADMIN`.

### Reject a pending reservation

- `POST /api/v1/reservations/{id}/reject`
- Requires `ROLE_MONITOR` or `ROLE_ADMIN`.

### Cancel a reservation

- `POST /api/v1/reservations/{id}/cancel`
- Requires the reservation owner, `ROLE_MONITOR`, or `ROLE_ADMIN`.
- Only `PENDING` and `APPROVED` reservations can be cancelled.

## Member Profile API

### Get current member profile

- `GET /api/v1/members/me`
- Requires `Authorization: Bearer <accessToken>`.
- Resolves the current member from the authenticated Spring Security context.
- Returns the persisted profile for the authenticated member.

### Get member profile by id

- `GET /api/v1/members/{id}`
- Requires `Authorization: Bearer <accessToken>` for a member with `ROLE_ADMIN`.
- Intended only for admin-only profile lookup because the response contains sensitive member profile data.

### Update current member profile

- `PUT /api/v1/members/me`
- Requires `Authorization: Bearer <accessToken>`.
- Editable fields are currently limited to `firstName`, `lastName`, `phone`, `bowType`, `bowCategory`, and `competitionCategory`.
- Sensitive/admin-controlled fields such as `email`, `dni`, `accountStatus`, `roles`, password data, and approval metadata remain non-editable in v1.
- If the access token is missing or invalid, `/api/v1/members/me` returns `401 Unauthorized`.
