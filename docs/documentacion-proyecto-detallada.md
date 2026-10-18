# Documentación detallada del proyecto

## 1. Visión general

El proyecto consiste en una plataforma para la gestión de un club de tiro con arco con tres frentes principales:

- backend
- web
- app móvil

La intención del sistema es cubrir la operación real del club, separando claramente los flujos públicos, los flujos de socio y los flujos administrativos.

## 2. Objetivo del proyecto

Construir un sistema centralizado que permita:

- registrar miembros del club
- autenticar usuarios según su rol
- gestionar reservas de dianas
- gestionar entrenamientos
- consultar palmarés y clasificaciones externas
- disponer de una capa administrativa real para la gestión del club

## 3. Alcance funcional

### 3.1 Público

La parte pública del sistema permite:

- visualizar la home pública
- acceder a cursos de iniciación
- acceder al flujo de registro

### 3.2 Miembros

Los miembros autenticados pueden:

- acceder al sistema
- consultar y editar su perfil dentro del alcance permitido
- consultar disponibilidad y solicitar reservas
- consultar entrenamientos y, si son alumnos, inscribirse
- consultar palmarés

### 3.3 Monitores

Los monitores pueden:

- publicar clases
- ver sus clases
- ver alumnos inscritos y confirmados en sus clases
- confirmar o rechazar inscripciones
- revisar reservas dentro del flujo operativo

### 3.4 Administración

La administración puede:

- revisar altas pendientes
- buscar miembros y editarlos
- dar de baja miembros sin borrado físico
- revisar reservas por fecha
- administrar fuentes y sincronización de FATA
- intervenir en clases creadas por monitores cuando sea necesario

## 4. Reglas de negocio relevantes

### 4.1 Miembros

- Un miembro puede ser alumno o monitor como tipo funcional.
- El administrador es un rol distinto del monitor.
- Una baja no elimina físicamente al miembro de la base de datos.
- Un miembro en baja no debe aparecer en flujos activos ni poder operar normalmente.

### 4.2 Reservas

- El usuario reserva por fecha y franja.
- No elige la diana física.
- El backend asigna automáticamente una diana libre.
- Solo hay 4 dianas reservables en total.

### 4.3 Entrenamientos

- El monitor crea clases.
- El alumno consulta clases por fecha.
- El administrador no crea clases como flujo principal.
- El administrador puede intervenir o eliminar clases de monitores si hace falta.

### 4.4 Palmarés

- Palmarés es una zona para miembros autenticados.
- Las clasificaciones externas FATA alimentan esta parte del sistema.
- La fuente FATA se sincroniza y persiste para no depender en tiempo real del HTML externo.

## 5. Arquitectura técnica

### 5.1 Backend

- Spring Boot
- Spring Security
- JWT + refresh token
- JPA
- Flyway
- MySQL

### 5.2 Web

- Angular
- estructura separada por flujos público, miembro y admin

### 5.3 Móvil

- Android Kotlin
- XML
- patrón MVVM

### 5.4 Despliegue local

- Docker Compose
- MySQL + backend + frontend

## 6. Estado actual del backend

El backend ya dispone de:

- autenticación completa
- control de sesión con refresh/logout
- perfil de miembro
- reservas operativas
- entrenamientos operativos
- panel administrativo
- integración FATA
- seguridad por roles

## 7. Estado actual de la web

La web ya dispone de:

- portada pública
- login y registro reales
- perfil real
- flujo real de reservas
- flujo real de entrenamiento
- palmarés integrado
- panel admin separado
- interfaz en español

## 8. Estado actual de la app móvil

La app móvil ya dispone de:

- login real
- registro real
- perfil real
- reservas reales
- entrenamiento real
- palmarés real
- refresh/logout

## 9. Módulo FATA

### 9.1 Objetivo

Permitir consumir, persistir y exponer resultados externos de la Federación Andaluza de Tiro con Arco sin depender directamente de su HTML en el frontend.

### 9.2 Fuentes actuales

- Sala 2025-2026
- Aire libre 2026
- Aire libre 2024-2025

### 9.3 Capacidades implementadas

- parser por fuente
- sincronización manual desde admin
- sincronización automática cada 48 horas
- snapshots históricos
- fallback al último snapshot válido
- fuentes administrables desde admin

## 10. Panel administrativo

El panel administrativo se ha ido refinando hasta separar claramente:

- gestión global
- operación diaria del monitor

Actualmente el admin tiene vistas específicas para:

- miembros
- reservas de diana
- altas pendientes
- FATA

## 11. Móvil: estado de madurez

Aunque la app móvil ya tiene varios verticales reales, todavía necesita:

- más pruebas automáticas
- más validación en dispositivo real
- pulido UX

La base, sin embargo, ya no es meramente estructural: es funcional.

## 12. Riesgos o deuda no bloqueante

- algunas áreas aún arrastran pequeños warnings de estilos
- faltan más tests Android propios
- Brevo todavía no está conectado
- quedan pequeños residuos internos de naming o copy no críticos

## 13. Próximos pasos sugeridos

### Opción A — despliegue

- decidir hosting/dominio
- preparar despliegue real
- revisar variables definitivas de entorno

### Opción B — móvil

- más tests
- más UX
- más validación real

### Opción C — integración de correo

- conectar Brevo
- activar envío real de notificaciones

## 14. Conclusión

El proyecto ya dispone de una base transversal real:

- backend funcional
- web usable
- móvil con varios verticales reales
- panel admin claro
- integración externa FATA operativa

El siguiente trabajo no es arrancar arquitectura, sino mejorar producto, despliegue e integración real.
