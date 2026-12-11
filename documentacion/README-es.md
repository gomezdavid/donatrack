# DonaTrack

Sistema distribuido para la gestión de donaciones. Los servicios Spring Boot comparten `common-lib` y se construyen desde el reactor Maven raíz.

---

## Requisitos previos

- JDK 21 y Maven 3.9+ para ejecutar servicios desde IntelliJ o Maven
- Docker para construir y ejecutar contenedores, y para los tests de logística (ver [Tests](#tests))

---

## Entorno completo con Docker Compose

Desde la raíz del repositorio, iniciar el stack completo:

```bash
docker compose up --build -d
```

Compose inicia MySQL, MongoDB, RabbitMQ, RustFS y los servicios de media, autenticación, donaciones, notificaciones, incentivos, logística y cliente web. La primera ejecución construye las imágenes y puede tardar varios minutos.

| Componente | URL local |
|---|---|
| Cliente web | http://localhost:8084 |
| Donaciones API | http://localhost:8080 |
| Notificaciones API | http://localhost:8081 |
| Incentivos API | http://localhost:8082 |
| Logística API | http://localhost:8083 |
| Autenticación API | http://localhost:8085 |
| Media API | http://localhost:8086 |
| Consola RustFS | http://localhost:9001 |
| Consola RabbitMQ | http://localhost:15672 |

Ver estado y logs:

```bash
docker compose ps
docker compose logs -f webclient-service
```

Para detener un servicio durante una prueba y volver a iniciarlo:

```bash
docker compose stop notificaciones-service
docker compose start notificaciones-service
```

Las bases y los objetos se conservan en volúmenes al detener o recrear contenedores. `docker compose down` elimina los contenedores y conserva los volúmenes. `docker compose down -v` también borra todos los datos locales.

Los puertos publicados escuchan solo en loopback. Los valores predeterminados de claves y contraseñas son únicamente para desarrollo local; no deben reutilizarse fuera de este entorno. Se pueden sobrescribir mediante variables como `DB_PASSWORD`, `JWT_SECRET`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `OBJECT_STORE_ACCESS_KEY`, `OBJECT_STORE_SECRET_KEY`, `MEDIA_SERVICE_SECRET`, `GOOGLE_CLIENT_ID`, `GOOGLE_REDIRECT_URI`, `ROUTE_GENERATOR_API_KEY`, `CALLBACK_URL` y `WEBHOOK_CLIENT_SECRET`.

La clave local de Route Generator permite iniciar logística, pero no autentica ante el proveedor. Para probar la planificación externa se necesita una `ROUTE_GENERATOR_API_KEY` válida y un `CALLBACK_URL` que el proveedor pueda alcanzar.

El login social es opcional; sin `GOOGLE_CLIENT_ID` no se habilita en Compose. Este entorno tampoco crea usuarios de demostración: deben registrarse o cargarse mediante el mecanismo de administración existente antes de probar cada rol.

---

## Estructura del repositorio

```
DonaTrack/
├── pom.xml                         # POM padre del reactor Maven
├── backend/common-lib/             # Código compartido
├── backend/*-service/              # Servicios Spring Boot
├── docker-compose.yml              # Entorno local completo
└── README.md
```

Cada servicio es una aplicación Spring Boot independiente que declara `common-lib` como dependencia local del reactor.

---

## Tecnologías

| Tecnología          | Versión       |
|---------------------|---------------|
| Java                | 21            |
| Spring Boot         | 4.0.5         |
| Spring Cloud BOM    | 2025.1.1      |
| Lombok              | 1.18.34       |
| Maven               | 3.9+          |

El BOM de Spring Cloud está declarado en el POM padre para que los módulos puedan incorporar dependencias de Spring Cloud sin especificar versión explícita.

---

## Desarrollo local (Maven)

Todos los comandos se ejecutan desde la **raíz del proyecto**.

### Compilar todos los módulos

```bash
mvn clean install
```

Esto construye `common-lib` primero y luego los servicios que dependen de ella.

### Ejecutar un servicio

```bash
# Servicio de donaciones (puerto 8080)
mvn spring-boot:run -pl backend/donaciones-service

# Servicio de notificaciones (puerto 8081)
mvn spring-boot:run -pl backend/notificaciones-service
```

Maven resuelve `common-lib` directamente desde el reactor, por lo que no hace falta instalarla por separado si se ejecuta desde la raíz.

### Tests

```bash
mvn test
```

No hace falta tener el compose levantado: donaciones y auth usan H2 en memoria y los otros servicios se simulan. Los tests de la API de logística guardan en un MongoDB de verdad que levanta Testcontainers (imagen `mongo:7`, se borra solo al terminar), así que **Docker tiene que estar corriendo**. Para un solo módulo: `mvn test -pl backend/logistica-service -am`.

---

## Construcción de imágenes Docker

Este proyecto utiliza una arquitectura multi-módulo de Maven. Los microservicios dependen del `pom.xml` padre y de `common-lib`, por lo que **el contexto de construcción de Docker siempre debe ser la raíz del proyecto**. Si se limita el contexto a la carpeta del microservicio, Maven fallará al no encontrar el POM padre ni las dependencias comunes.

### Construcción manual (CLI)

Posicionarse en la carpeta raíz del proyecto y pasar el Dockerfile con `-f`, dejando `.` como contexto:

```bash
# donaciones-service (expone el puerto 8080)
docker build -t donaciones-img -f backend/donaciones-service/Dockerfile .

# notificaciones-service (expone el puerto 8081)
docker build -t notificaciones-img -f backend/notificaciones-service/Dockerfile .
```

### Ejecutar los contenedores

```bash
docker run -p 8080:8080 donaciones-img
docker run -p 8081:8081 notificaciones-img
```

### Nota sobre `ARG SERVICE_NAME`

Cada Dockerfile define un `ARG SERVICE_NAME` cuyo valor por defecto ya coincide con el nombre del servicio (p. ej. `donaciones-service`). Solo es necesario sobreescribirlo si se reutiliza un Dockerfile genérico para construir un servicio diferente:

```bash
docker build --build-arg SERVICE_NAME=otro-service -f otro-service/Dockerfile .
```

---

## Almacenamiento de imágenes

Las imágenes se gestionan desde `media-service` y se guardan en RustFS (API compatible con S3); donaciones conserva únicamente el `mediaId`.
Para iniciar solo el almacenamiento local (en vez del stack completo):

```bash
docker compose up --build -d rustfs media-service
```

La consola de RustFS queda disponible en `http://localhost:9001`.
El endpoint HTTP de `media-service` se publica solo en loopback (`http://localhost:8086`).
Si se cambian las credenciales de RustFS, definir `OBJECT_STORE_ACCESS_KEY` y `OBJECT_STORE_SECRET_KEY`; `MEDIA_SERVICE_SECRET` configura
la clave compartida entre el servicio de donaciones y `media-service`. Los valores incluidos son exclusivamente para desarrollo local.

El volumen `media-data` conserva los objetos al recrear los contenedores. `media-service` crea el bucket al iniciar. Para una demostración limpia, los datos de dominio
deben crearse nuevamente con el esquema actualizado, ya que no se migran los BLOB anteriores.
