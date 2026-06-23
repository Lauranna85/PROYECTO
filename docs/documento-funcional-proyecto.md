# Documento funcional - Plataforma club de tiro con arco

## 1. Resumen del proyecto

Plataforma para la gestión de un club de entrenamiento de tiro con arco.

El proyecto se construirá por fases:

1. Backend en Spring Boot
2. Aplicación web en Angular
3. Aplicación móvil en Kotlin con arquitectura MVVM

La base de datos será MySQL.
El sistema deberá poder ejecutarse con Docker y quedar preparado para un futuro despliegue en Oracle Cloud.

## 2. Objetivo general

Centralizar la gestión básica del club para que sus miembros puedan:

- registrarse y acceder al sistema
- gestionar su perfil deportivo
- reservar dianas para entrenar
- inscribirse en clases publicadas por monitores
- consultar información de campeonatos y resultados
- informar al club de campeonatos externos en los que van a participar

## 3. Alcance inicial

La primera fase del proyecto incluye:

- backend Spring Boot
- frontend web Angular
- autenticación con Spring Security y tokens
- base de datos MySQL
- despliegue local con Docker

La aplicación móvil y la integración automática con fuentes externas de campeonatos quedan para fases posteriores.

## 4. Tipos de usuario y permisos

### 4.1 Miembro del club

Todo usuario operativo del sistema pertenece al club y se considera miembro.

### 4.2 Roles

Los miembros pueden tener varios roles de seguridad.

Roles contemplados:

- ALUMNO
- MONITOR
- ADMIN

### 4.3 Reglas de roles

- ALUMNO y MONITOR son excluyentes como tipo funcional
- ADMIN es un rol de permisos y puede coexistir con otros roles
- el administrador tiene permisos globales
- el monitor gestiona las clases de forma operativa

## 5. Registro, acceso y validación

### 5.1 Registro

Cualquier persona puede solicitar registro desde la web.

### 5.2 Datos mínimos de registro

- nombre
- apellidos
- email
- contraseña
- teléfono
- fecha de nacimiento
- DNI
- número de licencia
- fecha de caducidad de licencia

### 5.3 Validación administrativa

El registro no activa automáticamente la cuenta.

Un administrador debe validar:

- que la persona pertenece al club
- que la licencia de arco está en vigor

### 5.4 Acceso al sistema

- el usuario registrado queda en estado pendiente
- un usuario pendiente no puede iniciar sesión
- solo puede acceder cuando el administrador aprueba la cuenta

### 5.5 Confirmación por correo

El backend quedará preparado para confirmación por correo electrónico, pero esta funcionalidad queda desactivada por el momento.

## 6. Perfil del miembro

Cada miembro tendrá su propio perfil.

### 6.1 Datos del perfil

- nombre
- apellidos
- email
- teléfono
- fecha de nacimiento
- DNI
- número de licencia
- fecha de caducidad de licencia
- roles
- tipo de arco
- categoría deportiva

### 6.2 Tipos de arco

Tipos principales indicados:

- arco recurvo
- arco tradicional
- arco compuesto

Categorías relacionadas definidas por el negocio:

- arco olímpico
- arco desnudo / barebow
- arco tradicional
- arco compuesto

> Nota: en diseño técnico se deberá concretar si estos conceptos se modelan como dos campos distintos o como una jerarquía única validada.

### 6.3 Categorías de competición

- cadetes
- U15
- U18
- U21
- veteranos +50
- noveles
- discapacitados

### 6.4 Información deportiva visible en el perfil

El perfil deberá mostrar también:

- ranking del miembro
- campeonatos ganados
- puntuaciones obtenidas

## 7. Gestión de clases

### 7.1 Modelo operativo

Las clases las gestiona el monitor.
El administrador puede gestionarlas también por tener permisos globales.

### 7.2 Flujo funcional

1. el monitor publica una clase
2. el alumno se inscribe en la clase
3. el monitor confirma la inscripción

### 7.3 Restricciones actuales

- solo hay 2 clases al día
- franja de mañana
- franja de tarde
- por ahora no hay límite de plazas
- cada clase debe indicar con qué tipo de arco se entrenará

## 8. Reserva de dianas

### 8.1 Modelo de reserva

La reserva de dianas se realiza por:

- día
- franja horaria

### 8.2 Franjas horarias

- mañana: 08:00 a 15:00
- tarde: 15:00 a 22:00

### 8.3 Capacidad

- existen 4 dianas reservables en total

### 8.4 Reglas de negocio

- un alumno puede solicitar una reserva de diana
- la reserva del alumno debe ser autorizada manualmente por un monitor
- un alumno solo puede solicitar 1 diana por semana
- un monitor también puede reservar campo o diana

### 8.5 Estados previstos de reserva

- pendiente
- aprobada
- rechazada
- cancelada

## 9. Campeonatos y resultados

### 9.1 Alcance funcional

El sistema no gestionará la inscripción oficial a campeonatos.
Los miembros se apuntan por su cuenta en webs externas.

### 9.2 Lo que sí debe permitir el sistema

- consultar campeonatos
- consultar puntuaciones y resultados
- disponer de filtros de búsqueda
- permitir que un miembro informe que está inscrito en un campeonato externo

### 9.3 Regla para avisos de participación

- el aviso de participación no requiere validación
- se registra como dato informativo para el club

### 9.4 Tipos de campeonato o torneo

- indoor
- outdoor
- 3D
- dianas

### 9.5 Integración externa

Se quiere usar como referencia la web:

- https://arcoclubmalaka.com/palmares/

Situación actual:

- la integración automática queda aplazada
- la página observada carga el contenido de forma dinámica
- todavía no se conoce el origen real de los datos

## 10. Requisitos técnicos iniciales

### 10.1 Backend

- Spring Boot
- Spring Security
- autenticación basada en tokens
- API preparada para web y futura app móvil

### 10.2 Frontend web

- Angular
- login
- registro
- panel de perfil
- gestión de reservas
- gestión de clases
- consulta de campeonatos

### 10.3 Base de datos

- MySQL

### 10.4 Infraestructura

- dockerización del entorno
- preparación para despliegue futuro en Oracle Cloud

## 11. Módulos funcionales v1

1. autenticación y autorización
2. registro pendiente de validación
3. gestión de miembros y perfiles
4. gestión de clases
5. reserva de dianas
6. consulta de campeonatos y resultados
7. aviso de participación en campeonatos externos

## 12. Casos de uso iniciales

### CU-01 - Solicitar registro

**Actor principal:** visitante

**Descripción:** una persona solicita alta en la plataforma.

**Precondiciones:** ninguna.

**Flujo principal:**

1. el visitante accede al formulario de registro
2. introduce sus datos personales y de licencia
3. envía la solicitud
4. el sistema guarda la cuenta en estado pendiente
5. el sistema informa que la solicitud queda pendiente de revisión

**Postcondición:** existe una cuenta pendiente de validación.

### CU-02 - Aprobar registro de miembro

**Actor principal:** administrador

**Descripción:** el administrador valida una solicitud de alta.

**Precondiciones:** existe una cuenta pendiente.

**Flujo principal:**

1. el administrador consulta solicitudes pendientes
2. revisa pertenencia al club
3. revisa vigencia de la licencia
4. aprueba la cuenta
5. el sistema habilita el acceso

**Postcondición:** el miembro puede iniciar sesión.

### CU-03 - Iniciar sesión

**Actor principal:** miembro aprobado

**Descripción:** un miembro validado accede a la plataforma.

**Precondiciones:** cuenta aprobada y credenciales válidas.

**Flujo principal:**

1. el miembro introduce email y contraseña
2. el sistema valida credenciales y estado de cuenta
3. el sistema emite el token de acceso

**Postcondición:** sesión iniciada.

### CU-04 - Consultar y editar perfil

**Actor principal:** miembro

**Descripción:** el miembro consulta su información personal y deportiva.

**Precondiciones:** sesión iniciada.

**Flujo principal:**

1. el miembro accede a su perfil
2. consulta datos personales, licencia, roles y datos deportivos
3. consulta ranking, campeonatos y puntuaciones
4. actualiza los campos permitidos

**Postcondición:** perfil visualizado o actualizado.

### CU-05 - Publicar clase

**Actor principal:** monitor

**Descripción:** el monitor publica una clase en franja de mañana o tarde.

**Precondiciones:** sesión iniciada con rol monitor o admin.

**Flujo principal:**

1. el monitor crea la clase
2. indica fecha, franja horaria y tipo de arco
3. publica la clase

**Postcondición:** la clase queda disponible para inscripción.

### CU-06 - Inscribirse en una clase

**Actor principal:** alumno

**Descripción:** el alumno solicita plaza en una clase publicada.

**Precondiciones:** existe una clase publicada.

**Flujo principal:**

1. el alumno consulta clases disponibles
2. selecciona una clase
3. solicita inscripción
4. el sistema registra la solicitud
5. el monitor confirma posteriormente

**Postcondición:** inscripción registrada pendiente de confirmación.

### CU-07 - Confirmar inscripción en clase

**Actor principal:** monitor

**Descripción:** el monitor confirma una inscripción de alumno.

**Precondiciones:** existe una solicitud de inscripción.

**Flujo principal:**

1. el monitor consulta solicitudes de clase
2. revisa la solicitud
3. confirma la inscripción

**Postcondición:** alumno confirmado en la clase.

### CU-08 - Solicitar reserva de diana

**Actor principal:** alumno

**Descripción:** el alumno solicita reservar una diana para entrenar.

**Precondiciones:** sesión iniciada, límite semanal disponible, existencia de franja.

**Flujo principal:**

1. el alumno consulta disponibilidad
2. selecciona día y franja
3. envía la solicitud
4. el sistema valida el límite de una diana por semana
5. el sistema deja la reserva en estado pendiente

**Postcondición:** reserva pendiente de autorización.

### CU-09 - Aprobar reserva de diana

**Actor principal:** monitor

**Descripción:** el monitor aprueba o rechaza una solicitud de reserva.

**Precondiciones:** existe una solicitud pendiente.

**Flujo principal:**

1. el monitor consulta reservas pendientes
2. revisa fecha y franja
3. aprueba o rechaza la solicitud
4. el sistema actualiza el estado

**Postcondición:** reserva resuelta.

### CU-10 - Reservar diana como monitor

**Actor principal:** monitor

**Descripción:** el monitor registra una reserva de entrenamiento para sí mismo.

**Precondiciones:** sesión iniciada.

**Flujo principal:**

1. el monitor selecciona día y franja
2. el sistema valida disponibilidad sobre las 4 dianas
3. el sistema registra la reserva

**Postcondición:** reserva creada.

### CU-11 - Informar participación en campeonato externo

**Actor principal:** miembro

**Descripción:** el miembro comunica al club que está inscrito en un campeonato externo.

**Precondiciones:** sesión iniciada.

**Flujo principal:**

1. el miembro busca un campeonato
2. marca que va a participar
3. el sistema registra el aviso informativo

**Postcondición:** participación informada sin necesidad de validación.

### CU-12 - Consultar campeonatos y resultados

**Actor principal:** miembro

**Descripción:** el miembro consulta campeonatos, resultados y puntuaciones mediante filtros.

**Precondiciones:** información cargada en el sistema.

**Flujo principal:**

1. el miembro accede al listado de campeonatos
2. aplica filtros de búsqueda
3. consulta resultados y puntuaciones

**Postcondición:** información visualizada.

## 13. Reglas de negocio abiertas

Pendientes de definir en próximas iteraciones:

- modelo exacto entre tipo de arco y categoría de arco
- campos editables y no editables del perfil
- origen e importación real de campeonatos y puntuaciones
- reglas de cancelación de reservas
- reglas de cancelación de clases
- notificaciones por email
- detalle del sistema de ranking
- diseño de panel administrativo
- estrategia de seeds iniciales y datos maestros

## 14. Orden recomendado de construcción

### Fase 1

- backend base Spring Boot
- seguridad con tokens
- modelo de usuarios, roles y estados
- registro y validación administrativa

### Fase 2

- frontend web Angular
- login, registro y perfil
- clases y reservas

### Fase 3

- módulo de campeonatos y resultados
- mejoras de filtros
- investigación de integración externa

### Fase 4

- aplicación móvil Kotlin MVVM
- despliegue cloud
