# Android local setup guide

Esta carpeta contiene el proyecto Android nativo (`Kotlin + XML`, un solo módulo `app`) para la app mobile del club.

## Estado honesto

El proyecto quedó **preparado para que lo abras y termines de configurar localmente**, pero **no fue compilado en este entorno** porque acá faltan herramientas reales de Android:

- no hay Gradle CLI disponible
- no hay Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`)
- no hay Android SDK verificado (`sdkmanager`, `adb`)

O sea: el repo quedó mejor documentado y listo para bootstrap local, pero la compilación real todavía depende de tu máquina.

## Quick path

1. Abrí `D:\PROYECTO\mobile` en Android Studio.
2. Usá **JDK 17** para Gradle.
3. Instalá **Android SDK Platform 35** y aceptá las licencias que pida Android Studio.
4. Creá un `local.properties` real a partir de `local.properties.example`.
5. Sincronizá el proyecto.
6. Definí `mobileApiBaseUrl` según uses emulador o dispositivo físico.
7. Ejecutá el módulo `app`.

## Project facts you need locally

| Topic | Value |
|-------|-------|
| Android Gradle Plugin | `8.5.2` |
| Kotlin plugin | `2.0.21` |
| compileSdk | `35` |
| targetSdk | `35` |
| minSdk | `26` |
| Java / JDK | `17` |
| Module | `app` |
| Default backend URL | `http://10.0.2.2:8080/api/v1/` |

## Local setup in Android Studio

### 1) Open the correct folder

Abrí **`mobile/`** como proyecto raíz, no el repo completo como proyecto Android.

### 2) Configure the JDK

En Android Studio verificá que Gradle use **JDK 17**.

Si Android Studio te pregunta por el Gradle JDK, elegí uno de estos:

- Embedded JDK 17 de Android Studio, o
- una instalación local de JDK 17

### 3) Install the required SDK components

En **SDK Manager**, asegurate de tener como mínimo:

- **Android SDK Platform 35**
- **Android SDK Build-Tools** compatibles con API 35
- **Android SDK Platform-Tools**
- **Android Emulator** (si vas a usar emulador)

Si Android Studio te propone componentes extra durante el sync, instalalos.

### 4) Create `local.properties`

Copiá `local.properties.example` a `local.properties` y ajustá `sdk.dir` a tu máquina.

Ejemplos típicos en Windows:

```properties
sdk.dir=C\\:\\Users\\YOUR_USER\\AppData\\Local\\Android\\Sdk
```

o

```properties
sdk.dir=D\\:\\Android\\Sdk
```

`local.properties` ya está ignorado por Git.

### 5) Sync the project

Después de abrir el proyecto:

- dejá que Android Studio haga el primer sync
- si Android Studio ofrece generar archivos auxiliares locales, aceptá
- si pide actualizar índices o descargar dependencias, dejalo terminar

## Backend URL: emulator vs physical device

La app usa `BuildConfig.API_BASE_URL` y hoy toma el valor desde la propiedad Gradle `mobileApiBaseUrl`.

### Default behavior

Si no configurás nada, el proyecto usa:

```text
http://10.0.2.2:8080/api/v1/
```

Eso funciona para el **emulador Android estándar**, donde `10.0.2.2` apunta a la máquina host.

### If you use the Android emulator

Usá normalmente:

```properties
mobileApiBaseUrl=http://10.0.2.2:8080/api/v1/
```

### If you use a physical device

`10.0.2.2` **NO sirve** en un teléfono real. Tenés que usar la IP LAN de la PC donde corre el backend, por ejemplo:

```properties
mobileApiBaseUrl=http://192.168.1.20:8080/api/v1/
```

Requisitos importantes:

- el backend tiene que escuchar en una interfaz accesible desde la red local
- el teléfono y la PC tienen que estar en la misma red
- firewall/antivirus no debe bloquear el puerto `8080`

### Where to define `mobileApiBaseUrl`

Podés definirlo de cualquiera de estas maneras:

1. En tu `~/.gradle/gradle.properties`
2. Temporalmente en `mobile/gradle.properties` local
3. Desde Android Studio / Gradle command line como propiedad `-PmobileApiBaseUrl=...`

Ejemplo en `~/.gradle/gradle.properties`:

```properties
mobileApiBaseUrl=http://10.0.2.2:8080/api/v1/
```

## Recommended emulator settings

Si querés minimizar problemas de red, usá un AVD con:

- API 35 si está disponible, o una imagen reciente compatible
- Google APIs image
- acceso a internet habilitado

Después de iniciar el emulador, verificá que el backend local realmente esté corriendo antes de probar login, clases, reservas o palmarés.

## Package structure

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

## What still blocks verification from this environment

No puedo afirmar que compile acá porque faltan herramientas que no existen en este entorno:

- no hay `gradlew` / `gradlew.bat`
- no hay distribución de Gradle validada en repo
- no hay Android SDK confirmado
- no hay `adb` para ejecutar en emulador/dispositivo
- no hay manera verificable de correr `assembleDebug` o `installDebug`

## What you should do locally

1. Abrí `mobile/` en Android Studio.
2. Configurá JDK 17.
3. Instalá SDK Platform 35 + Platform-Tools + Emulator.
4. Creá `local.properties` real.
5. Configurá `mobileApiBaseUrl` según emulador o dispositivo.
6. Hacé sync.
7. Corré `app` en un emulador o teléfono.

## Notes

- `android:usesCleartextTraffic="true"` ya está habilitado porque el backend local actual usa HTTP durante desarrollo.
- El valor default de backend favorece emulador Android, no dispositivo físico.
- Si más adelante querés compilar por CLI fuera de Android Studio, vas a necesitar agregar o regenerar un **Gradle Wrapper real** desde una máquina que sí tenga Gradle instalado.
