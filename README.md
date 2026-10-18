# Archery Club Platform

## Local Docker stack

This repository now includes a practical local Docker stack for:

- MySQL
- Spring Boot backend
- Angular frontend web

### Verified status in this environment

- Verified: `docker compose config` succeeds for the root `compose.yaml`.
- Verified: backend packaging succeeds with `mvn -q -DskipTests package` in `backend/`.
- Verified: frontend production build succeeds with `npm run build` in `frontend/`.
- Not verified here: `docker compose up --build`, because Docker daemon access is not available in this environment.

### Run locally

1. Copy the local stack environment file:

```bash
cp .env.example .env
```

PowerShell:

```powershell
Copy-Item .env.example .env
```

2. Replace at least these placeholder values in `.env`:

- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- `APP_SECURITY_JWT_SECRET`

3. Start the stack from the repository root:

```bash
docker compose up --build
```

4. Open the app:

- frontend: `http://localhost:4200`
- backend API: `http://localhost:8080/api/v1`
- MySQL: `localhost:3306`

5. Stop the stack:

```bash
docker compose down
```

6. Remove containers and database volume for a clean reset:

```bash
docker compose down -v
```

## Notes

- The frontend uses `/api/v1` relative requests and the local web server proxies them to the backend container.
- The backend keeps direct port exposure on `8080` so you can still hit the API outside the frontend.
- `APP_FATA_AUTO_SYNC_ENABLED` defaults to `false` in the local Docker stack to avoid background external sync noise during local development.
- Mobile is intentionally out of scope for this Docker setup.
