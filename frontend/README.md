# Aplicación web

Interfaz de la plataforma del club de tiro con arco, desarrollada con componentes independientes de Angular.

## Tecnologías

- Angular 22
- Componentes independientes
- Angular Router
- Angular HttpClient
- SCSS

## Estructura del proyecto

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

## Configuración de la API

La aplicación obtiene la URL base de la API de los archivos de entorno de Angular:

- `src/environments/environment.ts`
- `src/environments/environment.development.ts`

Valor predeterminado:

```ts
/api/v1
```

Durante el desarrollo local, `ng serve` reenvía las solicitudes de `/api` a `http://localhost:8080` según la configuración de `proxy.conf.json`.
En Docker, Nginx reenvía estas solicitudes al contenedor del servidor.

## Ejecución local

```bash
npm install
npm start
```

Abre `http://localhost:4200/`.

El servidor de desarrollo reenvía las solicitudes de la API al servidor que se ejecuta en `http://localhost:8080`.

## Ejecución con Docker

Desde la raíz del repositorio, ejecuta los siguientes comandos. Omite el primero si ya tienes `.env` o no dispones de una plantilla `.env.example` en la raíz. Comprueba los valores de `.env` antes de iniciar los servicios.

```bash
cp .env.example .env
docker compose up --build
```

A continuación, abre `http://localhost:4200/`.

## Compilación

```bash
npm run build
```

## Funciones disponibles

La aplicación web incluye:

- Estructura principal y navegación.
- Inicio de sesión mediante `POST /api/v1/auth/login`.
- Conservación de la sesión en el almacenamiento local.
- Interceptor que añade el token de tipo `Bearer` a las solicitudes de la API.
- Carga inicial del perfil del miembro autenticado mediante `GET /api/v1/members/me`.
- Configuración de la API por entorno.
- Tarjeta reutilizable para las secciones de la interfaz.
- Renovación y cierre de sesión a través de la API.

## Autenticación

- La página de inicio de sesión se encuentra en `/login`.
- Al iniciar sesión, la aplicación guarda los tokens recibidos y consulta de inmediato `/members/me`.
- Las rutas protegidas redirigen a los usuarios no autenticados a `/login?redirectTo=...`.
- Al abrir la aplicación, se recupera la sesión guardada y se valida con una nueva consulta a `/members/me`.
- La sesión se renueva mediante `POST /api/v1/auth/refresh` y se cierra mediante `POST /api/v1/auth/logout`.
