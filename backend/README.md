# Servidor de Archery Club Platform, versión 1

El servidor de la plataforma del club de tiro con arco utiliza Spring Boot e incluye las funciones previstas para la primera versión.

## Tecnologías

- Java 21
- Spring Boot 3.x
- Maven
- Spring Web
- Spring Security
- Spring Data JPA
- MySQL
- Flyway
- Validación de datos

## Estructura del proyecto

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

El servidor incluye:

- Autenticación mediante JWT con tokens de acceso y renovación.
- Registro, aprobación, inicio de sesión, renovación, cierre de sesión y gestión del perfil de los miembros.
- Programación de clases y gestión de inscripciones.
- Consulta de disponibilidad, solicitud, revisión y cancelación de reservas de dianas.
- Administración del palmarés, avisos de participación y resultados.
- Repositorios JPA y gestión del esquema y los datos iniciales mediante Flyway.
- Ejecución local con Docker Compose y un archivo Dockerfile ligero.

El alcance de la versión 1 se limita a las funciones acordadas. Las que no se enumeran aquí corresponden a trabajos futuros y no a funciones parcialmente implementadas.

## Configuración local

### Proyecto completo: Docker Compose desde la raíz

El archivo `compose.yaml` de la raíz del repositorio configura los servicios del entorno local:

- MySQL
- Servidor de la API
- Aplicación web

Ejecuta estos comandos desde la raíz del repositorio. Omite la copia si ya existe `.env` o no tienes una plantilla `.env.example` en la raíz. Revisa las variables de `.env` antes de iniciar los servicios.

```bash
cp .env.example .env
docker compose up --build
```

La aplicación web en `http://localhost:4200` reenvía las solicitudes de `/api` al contenedor del servidor.

### Servidor y base de datos: Docker Compose desde `backend/`

Comprobaciones realizadas en el entorno de desarrollo:

- `docker compose config` validó la configuración estática de `compose.yaml`.
- No se comprobó `docker compose up --build` porque el servicio de Docker no estaba disponible.

Para trabajar únicamente en `backend/`, el archivo `backend/compose.yaml` permite iniciar MySQL y el servidor sin la aplicación web.

1. Desde `backend/`, copia el archivo de ejemplo con las variables de entorno:

```bash
cp .env.example .env
```

Equivalente en PowerShell:

```powershell
Copy-Item .env.example .env
```

2. Revisa `.env` antes de iniciar los servicios.
   El ejemplo contiene credenciales ficticias de desarrollo y una clave secreta de JWT de ejemplo.
   Sustituye al menos `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD` y `APP_SECURITY_JWT_SECRET` por valores locales propios.
   Compose detiene el inicio si faltan estas variables y la aplicación no arranca si la clave secreta de JWT conserva el valor de ejemplo.

3. Inicia los servicios:

```bash
docker compose up --build
```

El servicio de Docker debe estar en ejecución. No basta con tener instalada la interfaz de línea de comandos.

4. Accede a los servicios:

- Servidor: `http://localhost:8080`
- MySQL: `localhost:3306`

5. Para detener todos los servicios:

```bash
docker compose down
```

6. Para empezar de cero, elimina los contenedores y el volumen local de MySQL. **Esta operación borra los datos locales**:

```bash
docker compose down -v
```

### Ejecución local del servidor con MySQL en Docker Compose

En el entorno de desarrollo se comprobó la ejecución de las pruebas de Maven (`mvn test`), pero no el inicio completo del servidor conectado a MySQL en Docker.

Para ejecutar MySQL en Docker y Spring Boot directamente en tu equipo:

1. Inicia solo MySQL:

```bash
docker compose up -d mysql
```

2. Configura en la terminal o en el entorno de desarrollo las mismas variables que en `.env`. La aplicación admite una URL completa en `DB_URL` o parámetros de conexión independientes. No hay valores predeterminados para `DB_USERNAME`, `DB_PASSWORD` ni `APP_SECURITY_JWT_SECRET`:

```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=archery_club
export DB_USERNAME=local_app_user
export DB_PASSWORD=replace-with-a-local-db-password
export APP_SECURITY_JWT_SECRET=replace-with-a-real-local-secret
```

3. Ejecuta el servidor con Maven:

```bash
mvn spring-boot:run
```

También puedes generar el archivo JAR:

```bash
mvn clean package
```

### Estado de Maven Wrapper

El repositorio **no incluye** los archivos de Maven Wrapper.

Esta decisión es intencionada. Para ejecutar los comandos anteriores, utiliza una instalación local de Maven.

Si prefieres usar Maven Wrapper, genera los archivos desde `backend/` con el siguiente comando y añádelos al repositorio:

```bash
mvn -N wrapper:wrapper
```

Archivos previstos:

- `mvnw`
- `mvnw.cmd`
- `.mvn/wrapper/maven-wrapper.properties`
- `.mvn/wrapper/maven-wrapper.jar`

## Notas

- La autenticación no mantiene sesiones en el servidor. Las rutas protegidas validan tokens de acceso JWT de tipo `Bearer`.
- `GET /api/v1/admin/member-requests/pending`, `POST /api/v1/admin/member-requests/{memberId}/approve` y `POST /api/v1/admin/member-requests/{memberId}/reject` requieren `ROLE_ADMIN`.
- `GET /api/v1/members/me` y `PUT /api/v1/members/me` requieren un token JWT de tipo `Bearer` válido.
- `GET /api/v1/members/{id}` se reserva a `ROLE_ADMIN` porque devuelve datos personales sensibles.
- `/api/v1/auth/register` guarda una solicitud de alta pendiente y devuelve `409 Conflict` si el correo electrónico o el DNI ya están registrados. No emite tokens.
- `/api/v1/auth/login` comprueba la cuenta y la contraseña almacenada mediante una función de resumen. Solo permite el acceso a miembros en estado `ACTIVE`. Devuelve un token de acceso y otro de renovación, que se guarda en la base de datos.
- `/api/v1/auth/refresh` valida y sustituye el token de renovación guardado. Devuelve un nuevo token de acceso y el nuevo token de renovación.
- `/api/v1/auth/logout` revoca el token de renovación recibido y devuelve `204 No Content`.
- `SecurityConfig` deniega por defecto toda ruta no declarada (`anyRequest().denyAll()`). Al añadir una ruta, indica si es pública o requiere autorización.
- La conexión a la base de datos se puede configurar con `DB_URL` o con `DB_HOST`, `DB_PORT`, `DB_NAME` y `DB_OPTIONS` por separado, tanto en Docker Compose como en el equipo local.
- Ni `application.yml` ni `compose.yaml` proporcionan credenciales predeterminadas. Copia `.env.example` desde `backend/` y utiliza los valores locales solo en desarrollo.
- Al cancelar una clase, los alumnos confirmados ven el cambio de inmediato en la web y la aplicación móvil. El envío de correos aún no está activo: el proveedor predeterminado, `log`, solo guarda el aviso en los registros del servidor. No actives `brevo` hasta que se complete la integración.
- Las rutas de clases, reservas y palmarés están protegidas para evitar modificaciones sin autorización.
- Flyway crea los roles iniciales, las cuatro dianas disponibles para reservas y una cuenta de administrador.
- Las reservas de las cuatro dianas se gestionan por fecha y franja (`MORNING` o `AFTERNOON`). Las solicitudes de los alumnos requieren la aprobación de un monitor o administrador. Los monitores y administradores pueden reservar directamente.

## API de registro y aprobación de miembros

### Solicitar el alta de un miembro

- `POST /api/v1/auth/register`
- Crea una cuenta pendiente de aprobación con el rol correspondiente a `memberType`.
- Devuelve `202 Accepted` con el identificador del miembro, el correo normalizado, el estado de la cuenta, los nombres de los roles asignados y un mensaje que indica que un administrador debe aprobar la solicitud antes del primer acceso.
- Devuelve `409 Conflict` si se repite el correo o el DNI, incluso cuando las restricciones de unicidad de la base de datos detectan solicitudes simultáneas.

### Iniciar sesión con correo y contraseña

- `POST /api/v1/auth/login`
- Requiere una cuenta en estado `ACTIVE`.
- Comprueba la contraseña mediante el resumen criptográfico almacenado.
- Devuelve `200 OK` con los campos siguientes:
  - `accessToken`
  - `refreshToken`
  - `tokenType` (`Bearer`)
  - `expiresIn`
  - `accountStatus`
  - `message`
- Devuelve `401 Unauthorized` si las credenciales no son válidas.
- Devuelve `403 Forbidden` para cuentas en estado `PENDING_APPROVAL`, `REJECTED` o `DISABLED`.

### Renovar el token de acceso

- `POST /api/v1/auth/refresh`
- Requiere un token de renovación guardado, vigente y no revocado.
- Devuelve `200 OK` con un nuevo `accessToken`, un `refreshToken` que sustituye al anterior, `tokenType`, `expiresIn`, `accountStatus` y `message`.
- Devuelve `401 Unauthorized` si el token de renovación no es válido o ha caducado.

### Cerrar la sesión y revocar el token de renovación

- `POST /api/v1/auth/logout`
- Recibe el token de renovación en el cuerpo de la solicitud.
- Revoca el token de renovación activo, si existe, y devuelve siempre `204 No Content`.

### Consultar las solicitudes de alta pendientes

- `GET /api/v1/admin/member-requests/pending`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_ADMIN`.
- Devuelve las solicitudes pendientes ordenadas por fecha de creación.

### Aprobar una solicitud pendiente

- `POST /api/v1/admin/member-requests/{memberId}/approve`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_ADMIN`.
- Cambia el estado del miembro a `ACTIVE` y devuelve el nuevo estado y la fecha y hora de aprobación.

### Rechazar una solicitud pendiente

- `POST /api/v1/admin/member-requests/{memberId}/reject`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_ADMIN`.
- Cambia el estado del miembro a `REJECTED` y devuelve el nuevo estado.

## Alcance actual del servidor

- La versión 1 aplica las siguientes reglas de acceso:
  - Para consultar las clases es necesario iniciar sesión.
  - Publicar y gestionar clases requiere `ROLE_MONITOR` o `ROLE_ADMIN`.
  - Consultar inscripciones pendientes requiere `ROLE_MONITOR` o `ROLE_ADMIN`.
  - Inscribirse en una clase requiere `ROLE_STUDENT`.
  - Confirmar o rechazar inscripciones requiere `ROLE_MONITOR` o `ROLE_ADMIN`.
  - Para reservar o consultar la disponibilidad es necesario iniciar sesión.
  - Revisar, aprobar o rechazar reservas pendientes requiere `ROLE_MONITOR` o `ROLE_ADMIN`.
  - Solo el titular de la reserva o un usuario con `ROLE_MONITOR` o `ROLE_ADMIN` puede cancelarla.
  - Para consultar el palmarés, sus detalles y resultados o enviar avisos de participación es necesario iniciar sesión.

### Funciones aplazadas para versiones posteriores

- Límites de plazas, listas de espera y control de asistencia a las clases.
- Tarifas, pagos y reservas de varias dianas a la vez.
- Importación y sincronización del palmarés desde proveedores externos.
- Ampliación de los permisos de los miembros para editar campos de identidad y seguridad que controla la administración.
- Incorporación de los archivos de Maven Wrapper al repositorio.

### Configurar el palmarés en una instalación nueva

- Inicia sesión con la cuenta de administrador creada por Flyway.
- Crea cada entrada del palmarés mediante `POST /api/v1/admin/palmares`.
- Publica o corrige los resultados de cada miembro mediante `PUT /api/v1/admin/palmares/{palmaresId}/results/{memberId}`.
- Una vez creada la entrada, los miembros autenticados pueden consultar el listado, los detalles y los resultados, así como enviar avisos de participación.

## API de programación de clases

### Publicar una clase

- `POST /api/v1/classes`
- Se requiere `Authorization: Bearer <accessToken>` y uno de los roles `ROLE_MONITOR` o `ROLE_ADMIN`.
- Cuerpo de la solicitud:

```json
{
  "classDate": "2026-06-24",
  "timeSlot": "MORNING",
  "bowType": "RECURVE",
  "bowCategory": "OLYMPIC",
  "notes": "Clase de iniciación"
}
```

### Consultar inscripciones pendientes

- `GET /api/v1/classes/pending-enrollments`
- Se requiere `Authorization: Bearer <accessToken>` y uno de los roles `ROLE_MONITOR` o `ROLE_ADMIN`.
- Devuelve las solicitudes de inscripción ordenadas para que las revisen los monitores o administradores.

### Inscribirse en una clase

- `POST /api/v1/classes/{id}/enrollments`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_STUDENT`.
- Crea una inscripción en estado `REQUESTED` para que la revise un monitor o administrador.
- Devuelve `409 Conflict` si el alumno ya está inscrito en esa clase.

### Confirmar o rechazar una inscripción pendiente

- `POST /api/v1/classes/{id}/enrollments/{enrollmentId}/confirm`
- `POST /api/v1/classes/{id}/enrollments/{enrollmentId}/reject`
- Se requiere `Authorization: Bearer <accessToken>` y uno de los roles `ROLE_MONITOR` o `ROLE_ADMIN`.
- Solo se puede cambiar el estado de las inscripciones `REQUESTED`. Si se repite la decisión, se devuelve `409 Conflict`.
- La versión 1 no establece un límite de plazas por clase.

### Errores de la API de clases

- `404 Not Found`: no existe la clase o la inscripción.
- `403 Forbidden`: el usuario no tiene permiso para realizar la operación.
- `409 Conflict`: inscripción duplicada, franja de clase repetida o estado de clase o inscripción no válido.

## API del palmarés

### Consultar el listado del palmarés

- `GET /api/v1/palmares`
- Requiere autenticación.
- Parámetros de consulta opcionales:
  - `q`: busca por nombre, ubicación, modalidad o tipo de entorno sin distinguir entre mayúsculas y minúsculas.
  - `active`: filtra las entradas según estén activas o no.

### Crear una entrada del palmarés

- `POST /api/v1/admin/palmares`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_ADMIN`.
- Cuerpo de la solicitud:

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

- El servidor guarda las entradas creadas por la administración con `sourceType = MANUAL`.
- Devuelve `409 Conflict` si el intervalo de fechas no es válido.

### Consultar una entrada del palmarés

- `GET /api/v1/palmares/{id}`
- Requiere autenticación.
- Devuelve los datos de la entrada y el recuento de avisos de participación correspondiente al miembro actual.

### Enviar un aviso de participación

- `POST /api/v1/palmares/{id}/participation-notices`
- Requiere autenticación.
- Cuerpo de la solicitud:

```json
{
  "notes": "Tengo previsto participar con arco recurvo."
}
```

- Permite un aviso por miembro y entrada del palmarés.
- Devuelve `409 Conflict` si el miembro ya envió un aviso o el campeonato está inactivo.

### Consultar los resultados del palmarés

- `GET /api/v1/palmares/results`
- Requiere autenticación.
- Parámetros de consulta opcionales:
  - `palmaresId`
  - `memberId`
- Devuelve los resultados guardados junto con la información del campeonato y del miembro.

### Crear o actualizar un resultado del palmarés

- `PUT /api/v1/admin/palmares/{palmaresId}/results/{memberId}`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_ADMIN`.
- Cuerpo de la solicitud:

```json
{
  "rankingPosition": 1,
  "score": 640,
  "wonChampionship": true,
  "notes": "Medalla de oro"
}
```

- Crea el registro del resultado si aún no existe.
- Si ya existe, actualiza el registro del mismo campeonato y miembro.
- Devuelve `404 Not Found` si no existe la entrada del palmarés o el miembro.

## API de reservas de dianas

### Reglas de negocio

- Flyway crea exactamente cuatro dianas activas que se pueden reservar.
- Cada reserva corresponde a una fecha (`reservationDate`) y una franja horaria (`timeSlot`: `MORNING` o `AFTERNOON`).
- Los miembros solo eligen la fecha y la franja. El servidor asigna automáticamente una diana activa disponible.
- Cada alumno puede tener como máximo una reserva activa por semana ISO, de lunes a domingo. Solo cuentan las reservas en estado `PENDING` o `APPROVED`, no las que están en estado `REJECTED` o `CANCELLED`.
- Las solicitudes de los alumnos se crean en estado `PENDING`. Un monitor o administrador debe aprobarlas o rechazarlas.
- Las reservas de monitores y administradores se crean directamente en estado `APPROVED`.
- Si las cuatro dianas activas están ocupadas en una fecha y franja determinadas, el servidor rechaza nuevas reservas para ese turno.
- Una diana no puede tener dos reservas activas en la misma fecha y franja. La restricción de unicidad en la base de datos solo se aplica a los estados activos.

### Consultar la disponibilidad

- `GET /api/v1/reservations/availability?date=2026-06-24`
- El parámetro opcional `timeSlot` limita la respuesta a una franja. Si se omite, el servidor devuelve la disponibilidad de `MORNING` y `AFTERNOON` para la fecha indicada.
- Para cada franja, la respuesta indica el número total de dianas, cuántas están reservadas, cuántas quedan libres y si todavía se admiten reservas.
- Requiere autenticación.

### Crear una reserva

- `POST /api/v1/reservations`
- Requiere autenticación.
- Cuerpo de la solicitud:

```json
{
  "reservationDate": "2026-06-24",
  "timeSlot": "MORNING",
  "notes": "Necesito practicar en la línea de tiro."
}
```

- Las reservas de los alumnos quedan en estado `PENDING`.
- Los monitores y administradores reciben de inmediato una reserva en estado `APPROVED`.
- La respuesta incluye `targetId` y `targetCode` de la diana asignada. El solicitante no elige estos valores.
- Devuelve `409 Conflict` si se supera el límite semanal del alumno, no quedan dianas disponibles o el cambio de estado de la reserva no es válido.

### Consultar las reservas pendientes

- `GET /api/v1/reservations/pending`
- Requiere `ROLE_MONITOR` o `ROLE_ADMIN`.

### Aprobar una reserva pendiente

- `POST /api/v1/reservations/{id}/approve`
- Requiere `ROLE_MONITOR` o `ROLE_ADMIN`.

### Rechazar una reserva pendiente

- `POST /api/v1/reservations/{id}/reject`
- Requiere `ROLE_MONITOR` o `ROLE_ADMIN`.

### Cancelar una reserva

- `POST /api/v1/reservations/{id}/cancel`
- Solo puede cancelarla su titular o un usuario con `ROLE_MONITOR` o `ROLE_ADMIN`.
- Solo se pueden cancelar reservas en estado `PENDING` o `APPROVED`.

## API del perfil de miembro

### Consultar el perfil del miembro actual

- `GET /api/v1/members/me`
- Requiere `Authorization: Bearer <accessToken>`.
- Identifica al miembro actual a partir del contexto de autenticación de Spring Security.
- Devuelve el perfil guardado del miembro autenticado.

### Consultar el perfil de un miembro por identificador

- `GET /api/v1/members/{id}`
- Requiere `Authorization: Bearer <accessToken>` y el rol `ROLE_ADMIN`.
- Solo los administradores pueden realizar esta consulta porque la respuesta incluye datos personales sensibles.

### Actualizar el perfil del miembro actual

- `PUT /api/v1/members/me`
- Requiere `Authorization: Bearer <accessToken>`.
- Los únicos campos editables son `firstName`, `lastName`, `phone`, `bowType`, `bowCategory` y `competitionCategory`.
- La versión 1 no permite editar campos sensibles o reservados a la administración, como `email`, `dni`, `accountStatus`, `roles`, los datos de la contraseña y los metadatos de aprobación.
- Si falta el token de acceso o no es válido, `/api/v1/members/me` devuelve `401 Unauthorized`.
