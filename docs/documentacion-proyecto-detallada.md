# Documentación detallada del proyecto

## 1. Visión general

El proyecto consiste en una plataforma para la gestión de un club de tiro con arco con tres frentes principales:

- servidor
- web
- aplicación móvil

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

- consultar la página de inicio pública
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
- El servidor asigna automáticamente una diana libre.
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

### 5.1 Servidor

- Spring Boot
- Spring Security
- JWT y token de renovación
- JPA
- Flyway
- MySQL

### 5.2 Web

- Angular
- áreas separadas para visitantes, miembros y administradores

### 5.3 Móvil

- Android Kotlin
- XML
- patrón MVVM

### 5.4 Despliegue local

- Docker Compose
- MySQL, servidor y aplicación web

## 6. Estado actual del servidor

El servidor ya dispone de:

- autenticación completa
- renovación y cierre de sesión
- perfil de miembro
- reservas operativas
- entrenamientos operativos
- panel administrativo
- integración FATA
- seguridad por roles

## 7. Estado actual de la web

La web ya dispone de:

- portada pública
- inicio de sesión y registro
- perfil real
- flujo real de reservas
- flujo real de entrenamiento
- palmarés integrado
- panel de administración independiente
- interfaz en español

## 8. Estado actual de la aplicación móvil

La aplicación móvil ya dispone de:

- inicio de sesión
- registro real
- perfil real
- reservas reales
- entrenamiento real
- palmarés real
- renovación y cierre de sesión

## 9. Módulo FATA

### 9.1 Objetivo

Permitir consumir, persistir y exponer resultados externos de la Federación Andaluza de Tiro con Arco sin depender directamente de su HTML en la aplicación web.

### 9.2 Fuentes actuales

- Sala 2025-2026
- Aire libre 2026
- Aire libre 2024-2025

### 9.3 Capacidades implementadas

- analizador de datos para cada fuente
- sincronización manual desde el panel de administración
- sincronización automática cada 48 horas
- historial de datos sincronizados
- recuperación de la última copia válida en caso de error
- gestión de fuentes desde el panel de administración

## 10. Panel de administraciónistrativo

El panel administrativo se ha ido refinando hasta separar claramente:

- gestión global
- operación diaria del monitor

El administrador dispone de vistas específicas para:

- miembros
- reservas de diana
- altas pendientes
- FATA

## 11. Móvil: estado de madurez

Aunque la aplicación móvil ya ofrece varias funciones completas, todavía necesita:

- más pruebas automáticas
- más validación en dispositivo real
- mejoras en la experiencia de usuario

La base, sin embargo, ya no es meramente estructural: es funcional.

## 12. Riesgos o deuda no bloqueante

- quedan algunas advertencias sobre los estilos
- faltan pruebas específicas de Android
- Brevo todavía no está conectado
- quedan pequeños ajustes de nomenclatura y redacción interna

## 13. Próximos pasos sugeridos

### Opción A — despliegue

- elegir el alojamiento y el dominio
- preparar despliegue real
- revisar variables definitivas de entorno

### Opción B — móvil

- ampliar las pruebas
- mejorar la experiencia de usuario
- realizar más pruebas en dispositivos físicos

### Opción C — integración de correo

- conectar Brevo
- activar envío real de notificaciones

## 14. Conclusión

El proyecto ya dispone de una base transversal real:

- servidor funcional
- web usable
- aplicación móvil con varias funciones completas
- panel de administración claro
- integración externa FATA operativa

Los próximos pasos son mejorar el producto, preparar el despliegue y completar las integraciones.
