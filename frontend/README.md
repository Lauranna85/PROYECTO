# Frontend

Angular standalone frontend foundation for the archery club platform.

## Stack

- Angular 22
- Standalone components
- Angular Router
- Angular HttpClient
- SCSS

## Project structure

```text
src/
├─ app/
│  ├─ core/
│  │  ├─ config/
│  │  └─ layout/
│  ├─ features/
│  │  ├─ auth/
│  │  ├─ palmares/
│  │  ├─ classes/
│  │  ├─ dashboard/
│  │  ├─ member/
│  │  └─ reservations/
│  └─ shared/
│     └─ ui/
└─ environments/
```

## Backend configuration

The frontend reads the backend base URL from the Angular environment files:

- `src/environments/environment.ts`
- `src/environments/environment.development.ts`

Default value:

```ts
/api/v1
```

For local host-based development, `ng serve` proxies `/api` to `http://localhost:8080` through `proxy.conf.json`.
For the Docker stack, Nginx proxies `/api` to the backend container.

## Run locally

```bash
npm install
npm start
```

Open `http://localhost:4200/`.

The dev server proxies API calls to the backend running on `http://localhost:8080`.

## Run with Docker

From the repository root:

```bash
cp .env.example .env
docker compose up --build
```

Then open `http://localhost:4200/`.

## Build

```bash
npm run build
```

## Current scope

This frontend currently provides:

- app shell and navigation
- real login against `POST /api/v1/auth/login`
- persisted auth session in local storage
- bearer token interceptor for backend API requests
- authenticated member bootstrap from `GET /api/v1/members/me`
- environment-based API configuration
- reusable base UI section card
- backend refresh/logout integration

## Authentication flow

- Login lives at `/login`.
- On successful login, the frontend stores the returned tokens and immediately fetches `/members/me`.
- Protected routes currently redirect unauthenticated users to `/login?redirectTo=...`.
- The persisted session is rehydrated on application startup and validated by refetching `/members/me`.

- Refresh uses `POST /api/v1/auth/refresh` and logout uses `POST /api/v1/auth/logout`.
