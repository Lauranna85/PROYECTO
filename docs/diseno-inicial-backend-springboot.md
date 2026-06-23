# Diseño inicial backend Spring Boot

## 1. Objetivo

Definir la base técnica del backend para la primera fase del proyecto:

- autenticación y autorización
- registro pendiente de validación
- gestión de miembros
- clases
- reservas de dianas
- base preparada para campeonatos y resultados

## 2. Stack propuesto

- Java 21
- Spring Boot 3.x
- Spring Web
- Spring Security
- Spring Data JPA
- MySQL
- Flyway para migraciones
- Validation
- Lombok opcional
- Docker / Docker Compose

## 3. Estilo de arquitectura

Para este proyecto conviene una arquitectura modular por dominio, NO una estructura caótica por capas globales.

Estructura recomendada:

```text
src/main/java/com/club/archery
├─ common/
├─ config/
├─ security/
├─ auth/
├─ member/
├─ classschedule/
├─ reservation/
├─ championship/
└─ shared/
```

Cada módulo puede contener:

```text
<module>/
├─ api/
├─ application/
├─ domain/
├─ infrastructure/
└─ mapper/
```

## 4. Módulos iniciales

### 4.1 auth

Responsabilidades:

- registro
- login
- emisión de tokens
- validación de estado de cuenta

### 4.2 security

Responsabilidades:

- configuración Spring Security
- filtro JWT
- extracción de roles
- reglas de autorización

### 4.3 member

Responsabilidades:

- perfil del miembro
- roles
- tipo de miembro
- licencia
- categoría deportiva

### 4.4 classschedule

Responsabilidades:

- publicación de clases
- inscripción de alumnos
- confirmación por monitor

### 4.5 reservation

Responsabilidades:

- solicitud de reserva de diana
- aprobación manual por monitor
- validación de límite semanal
- control de disponibilidad sobre 4 dianas

### 4.6 championship

Responsabilidades iniciales:

- catálogo interno de campeonatos
- resultados y puntuaciones
- aviso de participación externa

> La importación automática desde la web externa queda fuera de esta primera base técnica.

## 5. Modelo de seguridad

## 5.1 Roles de seguridad

- ROLE_ADMIN
- ROLE_MONITOR
- ROLE_ALUMNO

## 5.2 Regla importante

Un miembro puede tener varios roles.

Pero a nivel de negocio:

- no debe coexistir ALUMNO y MONITOR al mismo tiempo como tipo funcional
- ADMIN sí puede coexistir con cualquiera de los anteriores

## 5.3 Estado de cuenta

Estados recomendados:

- PENDING_APPROVAL
- ACTIVE
- REJECTED
- DISABLED

Regla crítica:

- solo `ACTIVE` puede iniciar sesión

## 5.4 Tokens

Propuesta inicial:

- access token JWT
- refresh token persistido en base de datos

Esto da más control para logout, revocación y futura app móvil.

## 6. Modelo de dominio inicial

## 6.1 Entidad Member

Representa al miembro del club.

Campos principales:

- id
- firstName
- lastName
- email
- passwordHash
- phone
- dni
- birthDate
- memberType
- accountStatus
- licenseNumber
- licenseExpiryDate
- bowType
- bowCategory
- competitionCategory
- createdAt
- updatedAt
- approvedAt

### Reglas

- email único
- dni único
- licenseNumber no necesariamente único hasta validar negocio real
- password nunca en texto plano

## 6.2 Entidad Role

Campos:

- id
- code
- description

Valores iniciales:

- ADMIN
- MONITOR
- ALUMNO

## 6.3 Relación MemberRole

Tabla puente para relación N:M entre miembros y roles.

Campos:

- member_id
- role_id

## 6.4 Entidad RefreshToken

Campos:

- id
- memberId
- token
- expiresAt
- revokedAt
- createdAt

## 6.5 Entidad ClassSession

Representa una clase publicada.

Campos:

- id
- classDate
- timeSlot
- bowType
- bowCategory
- createdByMonitorId
- notes
- status
- createdAt
- updatedAt

Valores sugeridos de `timeSlot`:

- MORNING
- AFTERNOON

Valores sugeridos de `status`:

- PUBLISHED
- CANCELLED
- CLOSED

## 6.6 Entidad ClassEnrollment

Representa la inscripción de un alumno en una clase.

Campos:

- id
- classSessionId
- studentMemberId
- status
- confirmedByMonitorId
- confirmedAt
- createdAt

Valores sugeridos de `status`:

- REQUESTED
- CONFIRMED
- REJECTED
- CANCELLED

## 6.7 Entidad Target

Representa una diana física reservable.

Campos:

- id
- code
- name
- active

Datos semilla iniciales:

- TARGET-1
- TARGET-2
- TARGET-3
- TARGET-4

Esto es MUCHO mejor que guardar solo un número global, porque evita lógica rara más adelante.

## 6.8 Entidad TargetReservation

Representa la reserva de una diana.

Campos:

- id
- targetId
- memberId
- reservationDate
- timeSlot
- status
- requestType
- approvedByMonitorId
- approvedAt
- notes
- createdAt
- updatedAt

Valores sugeridos de `timeSlot`:

- MORNING
- AFTERNOON

Valores sugeridos de `status`:

- PENDING
- APPROVED
- REJECTED
- CANCELLED

Valores sugeridos de `requestType`:

- STUDENT_REQUEST
- MONITOR_DIRECT
- ADMIN_DIRECT

## 6.9 Entidad Championship

Campos iniciales:

- id
- name
- modality
- environmentType
- location
- startDate
- endDate
- sourceType
- externalUrl
- active
- createdAt
- updatedAt

Valores de ejemplo:

- modality: TARGET / THREE_D
- environmentType: INDOOR / OUTDOOR
- sourceType: MANUAL / IMPORTED

## 6.10 Entidad ChampionshipParticipationNotice

Aviso informativo de que un miembro participará en un campeonato externo.

Campos:

- id
- memberId
- championshipId
- notes
- createdAt

No requiere aprobación.

## 6.11 Entidad ChampionshipResult

Campos:

- id
- championshipId
- memberId
- rankingPosition
- score
- wonChampionship
- notes
- createdAt
- updatedAt

Esto alimenta el perfil deportivo.

## 7. Enums recomendados

## 7.1 MemberType

- STUDENT
- MONITOR

## 7.2 AccountStatus

- PENDING_APPROVAL
- ACTIVE
- REJECTED
- DISABLED

## 7.3 BowType

- RECURVE
- TRADITIONAL
- COMPOUND

## 7.4 BowCategory

- OLYMPIC
- BAREBOW
- TRADITIONAL
- COMPOUND

## 7.5 CompetitionCategory

- CADET
- U15
- U18
- U21
- VETERAN_OVER_50
- NOVICE
- DISABLED

## 7.6 TimeSlot

- MORNING
- AFTERNOON

## 8. Diseño inicial de base de datos

## 8.1 Tablas principales

- members
- roles
- member_roles
- refresh_tokens
- class_sessions
- class_enrollments
- targets
- target_reservations
- championships
- championship_participation_notices
- championship_results

## 8.2 Relaciones clave

- `members` N:M `roles`
- `class_sessions` 1:N `class_enrollments`
- `members` 1:N `class_enrollments`
- `targets` 1:N `target_reservations`
- `members` 1:N `target_reservations`
- `championships` 1:N `championship_participation_notices`
- `championships` 1:N `championship_results`
- `members` 1:N `championship_results`

## 8.3 Restricciones recomendadas

### members

- unique(email)
- unique(dni)

### roles

- unique(code)

### member_roles

- unique(member_id, role_id)

### class_sessions

- unique(class_date, time_slot, created_by_monitor_id)

> Esta restricción se puede revisar luego si un monitor puede publicar varias clases en la misma franja.

### class_enrollments

- unique(class_session_id, student_member_id)

### targets

- unique(code)

### target_reservations

- unique(target_id, reservation_date, time_slot)

### championship_participation_notices

- unique(member_id, championship_id)

### championship_results

- idealmente unique(championship_id, member_id)

## 9. Reglas de negocio que deben validarse en backend

## 9.1 Registro

- no permitir login si `accountStatus != ACTIVE`
- no permitir duplicados por email
- no permitir duplicados por DNI

## 9.2 Miembros

- impedir coexistencia de `memberType = STUDENT` y `memberType = MONITOR`
- permitir rol ADMIN combinado con el tipo funcional

## 9.3 Clases

- solo MONITOR o ADMIN pueden publicar clases
- solo ALUMNO puede inscribirse como alumno
- monitor confirma inscripción
- solo 2 franjas por día: MORNING y AFTERNOON

## 9.4 Reservas de diana

- alumno: máximo 1 reserva aprobable por semana
- alumno: requiere aprobación manual de monitor
- monitor: puede reservar directamente
- no superar disponibilidad de 4 dianas por franja y día
- no permitir doble reserva de una misma diana en la misma fecha y franja

## 9.5 Campeonatos

- el aviso de participación no requiere validación
- resultados y puntuaciones deben poder alimentar estadísticas del perfil

## 10. Endpoints iniciales sugeridos

## 10.1 Auth

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`

## 10.2 Administración de registros

- `GET /api/v1/admin/member-requests`
- `POST /api/v1/admin/member-requests/{memberId}/approve`
- `POST /api/v1/admin/member-requests/{memberId}/reject`

## 10.3 Perfil y miembros

- `GET /api/v1/members/me`
- `PUT /api/v1/members/me`
- `GET /api/v1/members/{id}`

## 10.4 Clases

- `POST /api/v1/classes`
- `GET /api/v1/classes`
- `POST /api/v1/classes/{id}/enrollments`
- `POST /api/v1/classes/{id}/enrollments/{enrollmentId}/confirm`
- `POST /api/v1/classes/{id}/enrollments/{enrollmentId}/reject`

## 10.5 Reservas

- `GET /api/v1/reservations/availability`
- `POST /api/v1/reservations`
- `GET /api/v1/reservations/pending`
- `POST /api/v1/reservations/{id}/approve`
- `POST /api/v1/reservations/{id}/reject`
- `POST /api/v1/reservations/{id}/cancel`

## 10.6 Campeonatos

- `GET /api/v1/championships`
- `GET /api/v1/championships/{id}`
- `POST /api/v1/championships/{id}/participation-notices`
- `GET /api/v1/championships/results`

## 11. Respuesta API recomendada

Formato de error consistente:

```json
{
  "timestamp": "2026-06-20T19:00:00Z",
  "status": 400,
  "code": "RESERVATION_WEEKLY_LIMIT_EXCEEDED",
  "message": "Student has already requested the weekly target limit",
  "path": "/api/v1/reservations"
}
```

Esto es importante para que Angular y la futura app móvil reaccionen bien.

## 12. Seeds iniciales recomendados

- roles: ADMIN, MONITOR, ALUMNO
- targets: 4 dianas
- usuario admin inicial

## 13. Orden técnico recomendado de implementación

### Iteración 1

- proyecto Spring Boot base
- seguridad JWT
- entidad Member
- roles
- registro
- login
- aprobación administrativa

### Iteración 2

- perfil miembro
- clases
- inscripciones a clases

### Iteración 3

- dianas
- reservas
- aprobación por monitor
- reglas de disponibilidad

### Iteración 4

- campeonatos
- resultados
- aviso de participación

## 14. Decisiones técnicas importantes

### 14.1 Separar `memberType` de `roles`

Esto es CLAVE.

- `memberType` expresa si el miembro opera como alumno o monitor
- `roles` expresan permisos de seguridad

Si mezclás ambas cosas en un solo campo, más adelante vas a romper permisos y reglas de negocio.

### 14.2 Modelar las 4 dianas como entidad `Target`

No conviene guardar solo “hay 4 disponibles”.

Conviene modelarlas como registros reales porque:

- simplifica disponibilidad
- permite trazabilidad
- permite mantenimiento futuro
- prepara el sistema para ampliaciones

### 14.3 Guardar refresh tokens en base de datos

Para un backend con web y futura app móvil, esto te da más control que trabajar solo con access token corto.

## 15. Puntos abiertos para la siguiente iteración

- decidir qué campos del perfil puede editar el propio miembro
- definir si bow type y bow category serán ambos obligatorios
- definir si una clase puede tener más de un monitor
- definir reglas de cancelación tardía
- definir ranking exacto del perfil
- definir si habrá auditoría de acciones administrativas
- definir estrategia de importación futura de campeonatos
