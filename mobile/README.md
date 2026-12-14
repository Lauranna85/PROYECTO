# Configuración local de la aplicación Android

Esta carpeta contiene la aplicación nativa del club para Android. Utiliza Kotlin y XML en un único módulo, `app`.

## Requisitos de compilación

El proyecto se puede abrir en Android Studio. La compilación no se verificó en el entorno original de desarrollo. Antes de compilar, comprueba los siguientes requisitos:

- JDK 17 para ejecutar Gradle.
- Gradle Wrapper, incluido en este repositorio (`gradlew`, `gradlew.bat` y `gradle/wrapper/*`).
- Android SDK y las herramientas `sdkmanager` y `adb`.

El Gradle Wrapper permite ejecutar la versión de Gradle del proyecto sin instalar Gradle por separado.

## Inicio rápido

1. Abre la carpeta `mobile/` en Android Studio.
2. Usa **JDK 17** para Gradle.
3. Instala **Android SDK Platform 35** y acepta las licencias que solicite Android Studio.
4. Crea `local.properties` a partir de `local.properties.example`.
5. Sincroniza el proyecto.
6. Configura `mobileApiBaseUrl` según utilices un emulador o un dispositivo físico.
7. Ejecuta el módulo `app`.

## Datos del proyecto

| Parámetro | Valor |
|-------|-------|
| Android Gradle Plugin | `8.10.1` |
| Complemento de Kotlin | `2.0.21` |
| compileSdk | `35` |
| targetSdk | `35` |
| minSdk | `26` |
| Java / JDK | `17` |
| Módulo | `app` |
| URL predeterminada de la API | `http://10.0.2.2:8080/api/v1/` |

## Configuración local en Android Studio

### 1) Abrir la carpeta del proyecto

Abre **`mobile/`** como carpeta raíz del proyecto Android, no el repositorio completo.

### 2) Configurar el JDK

En Android Studio, comprueba que Gradle utilice **JDK 17**.

Si Android Studio solicita el JDK para Gradle, selecciona una de estas opciones:

- El JDK 17 integrado en Android Studio, si está disponible.
- Una instalación local de JDK 17.

### 3) Instalar los componentes necesarios del SDK

En **SDK Manager**, comprueba que estén instalados, como mínimo, los siguientes componentes:

- **Android SDK Platform 35**
- **Android SDK Build-Tools** compatibles con API 35
- **Android SDK Platform-Tools**
- **Android Emulator** (si vas a utilizar un emulador)

Si Android Studio propone instalar componentes adicionales durante la sincronización, instálalos.

### 4) Crear `local.properties`

Copia `local.properties.example` en `local.properties` y ajusta `sdk.dir` a la ubicación del SDK en tu equipo.

Ejemplos típicos en Windows:

```properties
sdk.dir=C\\:\\Users\\YOUR_USER\\AppData\\Local\\Android\\Sdk
```

o

```properties
sdk.dir=D\\:\\Android\\Sdk
```

`local.properties` ya está ignorado por Git.

### 5) Sincronizar el proyecto

Después de abrir el proyecto:

- Espera a que Android Studio complete la primera sincronización.
- Si ofrece generar archivos auxiliares locales, acepta.
- Si necesita actualizar índices o descargar dependencias, espera a que termine.

## URL de la API según el dispositivo

La aplicación obtiene `BuildConfig.API_BASE_URL` de la propiedad `mobileApiBaseUrl` de Gradle.

### Configuración predeterminada

Si no defines esta propiedad, el proyecto utiliza:

```text
http://10.0.2.2:8080/api/v1/
```

En el **emulador estándar de Android**, `10.0.2.2` hace referencia al equipo en el que se ejecuta el emulador.

### Emulador de Android

Utiliza la siguiente configuración:

```properties
mobileApiBaseUrl=http://10.0.2.2:8080/api/v1/
```

### Dispositivo físico

La dirección `10.0.2.2` **no sirve para conectar un teléfono físico al servidor local**. Usa la dirección IP del equipo que ejecuta el servidor en la red local. Por ejemplo:

```properties
mobileApiBaseUrl=http://192.168.1.20:8080/api/v1/
```

Requisitos importantes:

- El servidor debe escuchar en una interfaz accesible desde la red local.
- El teléfono y el equipo deben estar conectados a la misma red.
- Ni el cortafuegos ni el antivirus deben bloquear el puerto `8080`.

### Dónde definir `mobileApiBaseUrl`

Puedes definir esta propiedad de las siguientes formas:

1. En `~/.gradle/gradle.properties`.
2. De forma temporal en la copia local de `mobile/gradle.properties`.
3. Desde Android Studio o la línea de comandos de Gradle, mediante la opción `-PmobileApiBaseUrl=...`.

Ejemplo en `~/.gradle/gradle.properties`:

```properties
mobileApiBaseUrl=http://10.0.2.2:8080/api/v1/
```

## Configuración recomendada del emulador

Para reducir los problemas de red, utiliza un dispositivo virtual de Android (AVD) con:

- API 35, si está disponible, o una imagen reciente compatible.
- Una imagen del sistema con las API de Google.
- Acceso a Internet habilitado.

Después de iniciar el emulador, comprueba que el servidor local esté en ejecución antes de probar el inicio de sesión, las clases, las reservas o el palmarés.

## Estructura de paquetes

```text
app/src/main/java/com/club/archery/mobile
├─ core/
│  ├─ data/
│  ├─ navigation/
│  └─ ui/
├─ features/
│  ├─ auth/
│  ├─ classes/
│  ├─ palmares/
│  ├─ profile/
│  └─ reservations/
├─ home/
└─ shared/
   └─ model/
```

## Comprobaciones antes de compilar

La presencia de los archivos del proyecto no garantiza que el entorno local esté listo. Comprueba lo siguiente:

- Puedes ejecutar `gradlew` o `gradlew.bat` desde `mobile/`.
- La distribución de Gradle indicada por el proyecto está disponible.
- Android Studio reconoce el SDK.
- `adb` detecta el emulador o dispositivo físico.
- Puedes ejecutar `assembleDebug` para compilar e `installDebug` para instalar la aplicación de depuración.

## Resumen de la configuración local

1. Abre `mobile/` en Android Studio.
2. Configura JDK 17.
3. Instala SDK Platform 35, Platform-Tools y Emulator.
4. Crea `local.properties` con la ruta del SDK.
5. Ajusta `mobileApiBaseUrl` para el emulador o dispositivo físico.
6. Sincroniza el proyecto.
7. Ejecuta `app` en un emulador o teléfono.

## Notas

- La opción `android:usesCleartextTraffic="true"` permite utilizar HTTP durante el desarrollo local.
- La URL predeterminada de la API está pensada para el emulador de Android, no para dispositivos físicos.
- Para compilar desde la línea de comandos sin abrir Android Studio, utiliza el Gradle Wrapper incluido en `mobile/`.
