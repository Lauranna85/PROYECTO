# Archery Club Platform: gestión de un club de tiro con arco

## Aplicación Android

[Descargar el APK de prueba para el emulador](https://raw.githubusercontent.com/Lauranna85/PROYECTO/master/descargas/Club-Arco-1.0.0-debug.apk)

Esta versión de depuración está firmada con una clave de desarrollo y requiere Android 8.0 o posterior. Para iniciar sesión y consultar datos, arranca los servicios de Docker como se explica más abajo. El APK se conecta al servidor del equipo desde el emulador de Android Studio mediante `http://10.0.2.2:8080/api/v1/`. Para instalarlo, arrastra el APK a la ventana del emulador.

### Generar el APK desde Windows

Instala el JDK 17 o 21 y la plataforma Android SDK 35. Abre `mobile/` en Android Studio para que configure la ruta del SDK en `mobile/local.properties`. También puedes copiar `mobile/local.properties.example` y ajustar `sdk.dir`.

Desde la raíz del repositorio, ejecuta en PowerShell:

```powershell
.\mobile\gradlew.bat -p mobile :app:assembleDebug "-PmobileApiBaseUrl=http://10.0.2.2:8080/api/v1/"
```

Gradle genera el archivo `mobile/app/build/outputs/apk/debug/app-debug.apk`. Para ejecutar las pruebas unitarias, usa `.\mobile\gradlew.bat -p mobile :app:testDebugUnitTest`.

### Usar un teléfono físico

Conecta el teléfono y el equipo a la misma red. Sustituye la IP de ejemplo por la del equipo que ejecuta el servidor, conserva la barra final y vuelve a compilar:

```powershell
.\mobile\gradlew.bat -p mobile :app:assembleDebug "-PmobileApiBaseUrl=http://192.168.1.20:8080/api/v1/"
```

Comprueba que el puerto 8080 sea accesible desde el teléfono. Copia el APK recién generado al dispositivo y ábrelo para instalarlo. Consulta la [guía de Android](mobile/README.md) para configurar el entorno.

## Entorno local con Docker

El entorno local incluye tres servicios:

- MySQL
- Servidor con Spring Boot
- Aplicación web con Angular

### Comprobaciones realizadas en el entorno de desarrollo

- `docker compose config` validó el archivo `compose.yaml` de la raíz.
- En `backend/`, `mvn -q -DskipTests package` generó el paquete del servidor sin ejecutar las pruebas.
- En `frontend/`, `npm run build` compiló la aplicación web para producción.
- No se comprobó `docker compose up --build` porque el servicio de Docker no estaba disponible en ese entorno.

### Ejecución local

1. Revisa el archivo `.env` de la raíz. Si ya existe, pasa al paso 2. Solo si dispones de una plantilla `.env.example` en la raíz y necesitas crear `.env`, usa uno de estos comandos:

```bash
cp .env.example .env
```

PowerShell:

```powershell
Copy-Item .env.example .env
```

2. Configura al menos las siguientes variables en `.env` con valores locales propios:

- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- `APP_SECURITY_JWT_SECRET`

3. Inicia los servicios desde la raíz del repositorio:

```bash
docker compose up --build
```

4. Accede a los servicios:

- Aplicación web: `http://localhost:4200`
- API del servidor: `http://localhost:8080/api/v1`
- MySQL: `localhost:3306`

5. Para detener todos los servicios:

```bash
docker compose down
```

6. Para empezar de cero, elimina los contenedores y el volumen de la base de datos. **Esta operación borra los datos locales de MySQL**:

```bash
docker compose down -v
```

## Notas

- La aplicación web envía solicitudes a la ruta relativa `/api/v1`. El servidor web local las reenvía al contenedor de Spring Boot.
- La API también está disponible directamente en el puerto `8080`, sin pasar por la aplicación web.
- En el entorno local de Docker, `APP_FATA_AUTO_SYNC_ENABLED` vale `false` de forma predeterminada para evitar la sincronización externa en segundo plano durante el desarrollo.
- Esta configuración de Docker no incluye la aplicación móvil.
