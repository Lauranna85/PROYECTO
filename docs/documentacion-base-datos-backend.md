# Documentación de base de datos del servidor

Este documento describe la estructura actual de la base de datos del servidor, las tablas principales, sus relaciones y las reglas importantes que hoy están reflejadas en las migraciones Flyway.

## Resumen rápido

- Motor objetivo: **MySQL**
- Gestión de esquema: **Flyway**
- Módulos principales reflejados en BD:
  - miembros y roles
  - autenticación
  - clases
  - reservas de dianas
  - palmarés
- Migraciones actuales:
  - `V1__initial_schema.sql`
  - `V2__enforce_member_registration_fields.sql`
  - `V3__limit_target_slot_uniqueness_to_active_reservations.sql`
  - `V4__seed_application_admin.sql`

## Convenciones generales

- Las claves primarias son `BIGINT AUTO_INCREMENT`
- Se usan columnas `created_at` y `updated_at` en la mayoría de tablas
- Los valores de tipos enumerados del servidor se guardan como `VARCHAR`
- La integridad entre módulos se protege con claves foráneas

## Mapa general de tablas

| Tabla | Propósito |
|---|---|
| `roles` | Catálogo de roles de seguridad |
| `members` | Miembros del club y administradores funcionales |
| `member_roles` | Relación N:M entre miembros y roles |
| `refresh_tokens` | Tokens de renovación almacenados |
| `class_sessions` | Clases publicadas |
| `class_enrollments` | Inscripciones de alumnos en clases |
| `targets` | Dianas disponibles para reserva |
| `target_reservations` | Reservas de dianas |
| `championships` | Palmarés |
| `championship_participation_notices` | Avisos de participación en palmarés |
| `championship_results` | Resultados y puntuaciones |

## Relaciones principales

```text
members ---< member_roles >--- roles
members ---< refresh_tokens
members ---< class_sessions (created_by_monitor_id)
members ---< class_enrollments (student_member_id / confirmed_by_monitor_id)
members ---< target_reservations (member_id / approved_by_monitor_id)
members ---< championship_participation_notices
members ---< championship_results

class_sessions ---< class_enrollments
targets ---< target_reservations
championships ---< championship_participation_notices
championships ---< championship_results
```

## Detalle por tabla

## 1. `roles`

Catálogo de roles de seguridad del sistema.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `code` | `VARCHAR(64)` | No | Código del rol |
| `description` | `VARCHAR(255)` | No | Descripción |
| `created_at` | `TIMESTAMP` | No | Fecha de creación |
| `updated_at` | `TIMESTAMP` | No | Fecha de actualización |

### Restricciones

- `uk_roles_code` sobre `code`

### Datos iniciales

- `ROLE_ADMIN`
- `ROLE_MONITOR`
- `ROLE_STUDENT`

## 2. `members`

Tabla principal de miembros.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `first_name` | `VARCHAR(100)` | No | Nombre |
| `last_name` | `VARCHAR(100)` | No | Apellidos |
| `email` | `VARCHAR(150)` | No | Correo electrónico de acceso |
| `password_hash` | `VARCHAR(255)` | No | Resumen criptográfico de la contraseña generado con BCrypt |
| `phone` | `VARCHAR(32)` | No | Teléfono |
| `dni` | `VARCHAR(32)` | No | Documento identificativo |
| `birth_date` | `DATE` | No | Fecha de nacimiento |
| `member_type` | `VARCHAR(32)` | No | Tipo funcional (`STUDENT` o `MONITOR`) |
| `account_status` | `VARCHAR(32)` | No | Estado de cuenta |
| `license_number` | `VARCHAR(64)` | No | Número de licencia |
| `license_expiry_date` | `DATE` | No | Caducidad de licencia |
| `bow_type` | `VARCHAR(32)` | Sí | Tipo de arco |
| `bow_category` | `VARCHAR(32)` | Sí | Categoría del arco |
| `competition_category` | `VARCHAR(32)` | Sí | Categoría competitiva |
| `approved_at` | `TIMESTAMP` | Sí | Fecha de aprobación |
| `created_at` | `TIMESTAMP` | No | Fecha de creación |
| `updated_at` | `TIMESTAMP` | No | Fecha de actualización |

### Restricciones

- `uk_members_email` sobre `email`
- `uk_members_dni` sobre `dni`

### Reglas importantes

- tras `V2`, `phone`, `birth_date`, `license_number` y `license_expiry_date` son obligatorios
- `member_type` expresa el tipo funcional del miembro
- los permisos reales se completan con la tabla `member_roles`

## 3. `member_roles`

Relaciona miembros con roles de seguridad.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `member_id` | `BIGINT` | No | FK a `members.id` |
| `role_id` | `BIGINT` | No | FK a `roles.id` |

### Clave y relaciones

- clave primaria compuesta: (`member_id`, `role_id`)
- `fk_member_roles_member`
- `fk_member_roles_role`

## 4. `refresh_tokens`

Almacena los tokens de renovación del sistema.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `member_id` | `BIGINT` | No | FK al miembro |
| `token` | `VARCHAR(255)` | No | Valor del token de renovación |
| `expires_at` | `TIMESTAMP` | No | Expiración |
| `revoked_at` | `TIMESTAMP` | Sí | Revocación |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

### Restricciones

- `uk_refresh_tokens_token` sobre `token`
- `fk_refresh_tokens_member`

## 5. `class_sessions`

Representa clases publicadas por monitores.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `class_date` | `DATE` | No | Fecha de la clase |
| `time_slot` | `VARCHAR(32)` | No | Franja (`MORNING`, `AFTERNOON`) |
| `bow_type` | `VARCHAR(32)` | No | Tipo de arco |
| `bow_category` | `VARCHAR(32)` | No | Categoría de arco |
| `created_by_monitor_id` | `BIGINT` | No | Miembro monitor creador |
| `notes` | `TEXT` | Sí | Notas |
| `status` | `VARCHAR(32)` | No | Estado de la clase |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

### Restricciones

- `uk_class_sessions_slot_monitor` sobre (`class_date`, `time_slot`, `created_by_monitor_id`)
- `fk_class_sessions_monitor`

### Significado

Un mismo monitor no puede tener duplicada la misma clase en la misma fecha y franja.

## 6. `class_enrollments`

Inscripciones de alumnos en clases.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `class_session_id` | `BIGINT` | No | FK a la clase |
| `student_member_id` | `BIGINT` | No | Alumno inscrito |
| `status` | `VARCHAR(32)` | No | Estado de inscripción |
| `confirmed_by_monitor_id` | `BIGINT` | Sí | Monitor que confirma/rechaza |
| `confirmed_at` | `TIMESTAMP` | Sí | Fecha de revisión |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

### Restricciones

- `uk_class_enrollments_session_student` sobre (`class_session_id`, `student_member_id`)
- `fk_class_enrollments_session`
- `fk_class_enrollments_student`
- `fk_class_enrollments_monitor`

## 7. `targets`

Catálogo de dianas reservables.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `code` | `VARCHAR(64)` | No | Código lógico |
| `name` | `VARCHAR(100)` | No | Nombre visible |
| `active` | `BIT` | No | Indica si la diana está activa |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

### Restricciones

- `uk_targets_code` sobre `code`

### Datos iniciales

- `TARGET-1`
- `TARGET-2`
- `TARGET-3`
- `TARGET-4`

## 8. `target_reservations`

Tabla central del módulo de reservas.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `target_id` | `BIGINT` | No | FK a la diana |
| `member_id` | `BIGINT` | No | Miembro solicitante |
| `reservation_date` | `DATE` | No | Fecha de reserva |
| `time_slot` | `VARCHAR(32)` | No | Franja |
| `status` | `VARCHAR(32)` | No | Estado (`PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`) |
| `request_type` | `VARCHAR(32)` | No | Tipo de solicitud |
| `approved_by_monitor_id` | `BIGINT` | Sí | Monitor que aprueba |
| `approved_at` | `TIMESTAMP` | Sí | Fecha de aprobación |
| `notes` | `TEXT` | Sí | Notas |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |
| `active_reservation_blocker` | `TINYINT` generado | Sí | Columna calculada para bloquear solo reservas activas |

### Restricciones y claves

- `fk_target_reservations_target`
- `fk_target_reservations_member`
- `fk_target_reservations_monitor`
- índice único activo: `uk_target_reservations_active_slot`

### Regla clave introducida en `V3`

Solo bloquean la reutilización de una diana en la misma fecha/franja las reservas con estado:

- `PENDING`
- `APPROVED`

Las reservas:

- `REJECTED`
- `CANCELLED`

no deben bloquear la reutilización.

Eso se implementa con la columna generada `active_reservation_blocker`.

## 9. `championships`

Catálogo de palmarés.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `name` | `VARCHAR(150)` | No | Nombre |
| `modality` | `VARCHAR(32)` | No | Modalidad |
| `environment_type` | `VARCHAR(32)` | No | Indoor/Outdoor |
| `location` | `VARCHAR(150)` | No | Ubicación |
| `start_date` | `DATE` | No | Inicio |
| `end_date` | `DATE` | No | Fin |
| `source_type` | `VARCHAR(32)` | No | Origen del dato |
| `external_url` | `VARCHAR(512)` | Sí | Enlace externo |
| `active` | `BIT` | No | Estado lógico |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

## 10. `championship_participation_notices`

Avisos de participación de miembros en palmarés.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `member_id` | `BIGINT` | No | Miembro |
| `championship_id` | `BIGINT` | No | Campeonato |
| `notes` | `TEXT` | Sí | Notas |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

### Restricciones

- `uk_championship_notices_member_championship`
- `fk_championship_notices_member`
- `fk_championship_notices_championship`

## 11. `championship_results`

Resultados deportivos de miembros en palmarés.

### Columnas

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | `BIGINT` | No | Clave primaria |
| `championship_id` | `BIGINT` | No | Campeonato |
| `member_id` | `BIGINT` | No | Miembro |
| `ranking_position` | `INT` | Sí | Posición |
| `score` | `INT` | Sí | Puntuación |
| `won_championship` | `BIT` | No | Indica si ganó |
| `notes` | `TEXT` | Sí | Notas |
| `created_at` | `TIMESTAMP` | No | Creación |
| `updated_at` | `TIMESTAMP` | No | Actualización |

### Restricciones

- `uk_championship_results_member_championship`
- `fk_championship_results_championship`
- `fk_championship_results_member`

## Cambios introducidos por migraciones posteriores

## `V2__enforce_member_registration_fields.sql`

Hace obligatorios en `members`:

- `phone`
- `birth_date`
- `license_number`
- `license_expiry_date`

## `V3__limit_target_slot_uniqueness_to_active_reservations.sql`

Corrige el modelo de reservas para que la unicidad de diana/fecha/franja solo se aplique a reservas activas.

## `V4__seed_application_admin.sql`

Crea un usuario administrador inicial del sistema y le asigna:

- `ROLE_ADMIN`
- `ROLE_MONITOR`

Además:

- lo deja en estado `ACTIVE`
- usa inserciones protegidas para evitar duplicación en arranques normales

## Índices y unicidades más importantes

| Tabla | Restricción | Significado |
|---|---|---|
| `roles` | `uk_roles_code` | No puede haber dos roles con el mismo código |
| `members` | `uk_members_email` | Correo electrónico único |
| `members` | `uk_members_dni` | DNI único |
| `member_roles` | PK compuesta | Un rol no se repite en el mismo miembro |
| `class_sessions` | `uk_class_sessions_slot_monitor` | Un monitor no puede duplicar una clase en la misma fecha y franja |
| `class_enrollments` | `uk_class_enrollments_session_student` | Un alumno no se inscribe dos veces en la misma clase |
| `targets` | `uk_targets_code` | Código de diana único |
| `target_reservations` | `uk_target_reservations_active_slot` | Una diana no puede tener dos reservas activas en la misma fecha/franja |
| `championship_participation_notices` | `uk_championship_notices_member_championship` | Un miembro no puede enviar dos avisos para el mismo campeonato |
| `championship_results` | `uk_championship_results_member_championship` | Un miembro no duplica resultado en el mismo campeonato |

## Reglas funcionales reflejadas en BD

### Miembros

- correo electrónico único
- DNI único
- campos de registro relevantes obligatorios

### Clases

- unicidad por monitor + fecha + franja
- unicidad de inscripción alumno/clase

### Reservas

- cuatro dianas iniciales
- unicidad real solo para reservas activas

### Palmarés

- unicidad de aviso por miembro/campeonato
- unicidad de resultado por miembro/campeonato

## Limitaciones y observaciones actuales

- la base de datos está modelada en inglés a nivel técnico
- la documentación funcional y de negocio puede mantenerse en castellano sin cambiar contratos del servidor
- algunas reglas complejas siguen resueltas en servicio y no solo en esquema
- el módulo de autenticación usa `refresh_tokens` persistidos, pero su endurecimiento futuro todavía puede crecer

## Archivos fuente de referencia

- `backend/src/main/resources/db/migration/V1__initial_schema.sql`
- `backend/src/main/resources/db/migration/V2__enforce_member_registration_fields.sql`
- `backend/src/main/resources/db/migration/V3__limit_target_slot_uniqueness_to_active_reservations.sql`
- `backend/src/main/resources/db/migration/V4__seed_application_admin.sql`
