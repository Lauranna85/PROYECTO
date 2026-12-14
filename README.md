# Archery Club Platform: gestión de un club de tiro con arco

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
