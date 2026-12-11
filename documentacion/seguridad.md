# Seguridad y control (Entrega 6)

Resumen de lo que endurecimos en la entrega 6, qué variables de entorno necesita cada servicio y qué
tiene que tener en cuenta el que agregue pantallas o servicios nuevos.

## 1. Qué cambió

| Tema | Antes | Ahora |
|---|---|---|
| Contraseñas de usuarios | En texto plano en la base de auth y devueltas en `GET /usuarios` | BCrypt. Al arrancar, auth pasa a hash las que todavía estaban en texto plano. Ninguna respuesta devuelve la contraseña |
| Admin inicial | Seeder con `admin1234` por defecto en el código | Sin clave por defecto: si no está `DONATRACK_ADMIN_PASSWORD` no se crea (queda un warn en el log). Se guarda con BCrypt |
| Secretos | Clave de Gmail, SID/token de Twilio y secretos de servicio escritos en los `application.properties` | Salen de variables de entorno (`.env` en docker, variables en Render) |
| Cliente web | CSRF apagado, logout por GET, mensajes internos de las excepciones en pantalla | CSRF prendido, logout por POST, cabeceras de seguridad, mensajes genéricos (el detalle va al log) |
| Actuator | `/actuator/prometheus` abierto a cualquiera | Solo health (con liveness/readiness) es público. Las métricas piden basic auth |
| Rate limiting | Detrás del proxy de Render todos compartían la misma IP; el mapa de contadores podía crecer sin límite | Toma la IP del cliente de `X-Forwarded-For` y limpia los contadores en cada cambio de minuto |
| Infra del compose | RabbitMQ `guest/guest`, Grafana `admin/admin` | Claves desde el `.env` (con valores locales por defecto distintos a los de fábrica) |

## 2. Contraseñas (auth-service)

- `ContrasenaHandler` hashea con `BCryptPasswordEncoder` en el alta, la edición y el cambio de clave, y verifica en el login.
- `MigradorContrasenas` corre al arrancar auth: toda contraseña que no empiece con `$2` (prefijo de BCrypt) se pasa a hash. Así las bases que ya teníamos siguen entrando con la misma clave.
- Si igual aparece una clave en texto plano (por ejemplo cargada a mano con SQL después de arrancar), el login la acepta una vez y la guarda hasheada en ese momento.
- El login responde el mismo mensaje si el usuario no existe o si la clave está mal, para no dar pistas de qué usuarios existen.
- `UsuarioResponse` ya no tiene el campo `contrasena`. Donaciones, para el mail de bienvenida del alta de un donante y para el de credenciales temporales del importador CSV, usa la clave que generó o recibió él al crear el usuario, no la que devolvía auth.
- Un error inesperado en auth devuelve "Ocurrió un error inesperado" y el detalle queda en el log.

## 3. Variables de entorno

Los valores por defecto marcados como "dev" son los que ya estaban en el repo y sirven **solo para
desarrollo local**. En Render se generan nuevos y se cargan como variables de cada servicio.

| Servicio | Variable | Property | Por defecto | ¿Secreto? |
|---|---|---|---|---|
| todos los que usan JWT | `JWT_SECRET` | `jwt.secret` | valor dev (el mismo en todos) | sí |
| donaciones, incentivos, logística, notificaciones, webclient, auth | `SERVICE_SECRET` | `service.secret` | valor dev de cada servicio | sí |
| auth | `DONACIONES_SERVICE_SECRET` | `services.secrets.donaciones-service` | valor dev | sí |
| auth | `INCENTIVOS_SERVICE_SECRET` | `services.secrets.incentivos-service` | valor dev | sí |
| auth | `LOGISTICA_SERVICE_SECRET` | `services.secrets.logistica-service` | valor dev | sí |
| auth | `NOTIFICACIONES_SERVICE_SECRET` | `services.secrets.notificaciones-service` | valor dev | sí |
| auth | `WEBCLIENT_SERVICE_SECRET` | `services.secrets.webClient-service` | valor dev | sí |
| auth | `N8N_SERVICE_SECRET` | `services.secrets.n8n-service` | valor dev | sí |
| auth | `DONATRACK_ADMIN_USERNAME` | `donatrack.admin.username` | `admin` | no |
| auth | `DONATRACK_ADMIN_PASSWORD` | `donatrack.admin.password` | vacío (no crea el admin); en el compose `admin1234` | sí |
| auth | `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | `google.client-id` / `google.client-secret` | vacío | el secret sí |
| notificaciones | `MAIL_USERNAME` | `spring.mail.username` | vacío | no |
| notificaciones | `MAIL_PASSWORD` | `spring.mail.password` | vacío | sí |
| notificaciones | `MAIL_FROM` | `mail.from` | vacío | no |
| notificaciones | `TWILIO_ACCOUNT_SID` | `twilio.account-sid` | vacío | sí |
| notificaciones | `TWILIO_AUTH_TOKEN` | `twilio.auth-token` | vacío | sí |
| notificaciones | `TWILIO_NUMERO_REMITENTE` | `twilio.numero-remitente` | vacío | no |
| notificaciones | `TWILIO_WHATSAPP_NUMERO_REMITENTE` | `twilio.whatsapp.numero-remitente` | vacío | no |
| notificaciones, incentivos | `SHOW_SQL` | `spring.jpa.show-sql` | `false` | no |
| todos (incluido media) | `METRICS_PASSWORD` | se lee directo en `SecurityConfig` / `MetricasFilter` | vacío (nadie lee las métricas); en el compose `local-metrics-password` | sí |
| webclient | `SESSION_COOKIE_SECURE` | `server.servlet.session.cookie.secure` | `false` (en Render va `true`) | no |
| webclient | `RATE_LIMIT_REQUESTS_PER_MINUTE` | `app.rate-limit.requests-per-minute` | `120` | no |
| donaciones, media | `MEDIA_SERVICE_SECRET` | `media.service.secret` / `media.service-secret` | valor dev | sí |
| incentivos, logística, notificaciones | `SPRING_RABBITMQ_USERNAME` / `SPRING_RABBITMQ_PASSWORD` | `spring.rabbitmq.*` | `donatrack` / valor dev | la clave sí |
| compose: rabbitmq | `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `RABBITMQ_DEFAULT_USER/PASS` | `donatrack` / valor dev | la clave sí |
| compose: grafana | `GRAFANA_ADMIN_USER` / `GRAFANA_ADMIN_PASSWORD` | `GF_SECURITY_ADMIN_*` | `admin` / valor dev | la clave sí |

Cada servicio usa **su** `SERVICE_SECRET`, y tiene que ser igual a la variable `<SERVICIO>_SERVICE_SECRET`
que recibe auth. Si se suma un servicio nuevo que pide token de servicio: agregarlo a `PERMISOS` en
`ServicioHandler`, sumar en auth una línea `services.secrets.<nombre>=${<NOMBRE>_SERVICE_SECRET:...}`
(una property explícita por servicio: las claves con guión de un map no se pueden pasar como variable
de entorno) y darle al servicio nuevo su `SERVICE_SECRET`.

### Docker compose

- `docker compose` lee solo el archivo `.env` de la raíz. Está en el `.gitignore`; la plantilla es `.env.example` (`cp .env.example .env`).
- Sin `.env` el compose levanta igual con los valores locales, pero notificaciones no manda mails ni SMS (las notificaciones quedan canceladas y se loguea el motivo).
- Ojo con MySQL y Grafana: toman la clave solo cuando se crea su volumen. Si se cambia `DB_PASSWORD` o `GRAFANA_ADMIN_PASSWORD` con el volumen ya creado sigue valiendo la vieja (para grafana: `docker compose exec grafana grafana cli admin reset-admin-password <nueva>`).
- RabbitMQ ya no usa `guest/guest`. Los valores locales por defecto del compose coinciden con los de los `application.yaml`, así un servicio levantado desde IntelliJ se sigue conectando al rabbit del compose.

### Desde IntelliJ / maven

Igual que con `~/.donatrack/google.env`, notificaciones importa `~/.donatrack/notificaciones.env`
(formato `CLAVE=valor`, una por línea) si existe:

```
MAIL_USERNAME=...
MAIL_PASSWORD=...
MAIL_FROM=...
TWILIO_ACCOUNT_SID=...
TWILIO_AUTH_TOKEN=...
TWILIO_NUMERO_REMITENTE=...
TWILIO_WHATSAPP_NUMERO_REMITENTE=...
```

Logística hace lo mismo con `~/.donatrack/logistica.env`:

```
ROUTE_GENERATOR_API_KEY=...
WEBHOOK_CLIENT_SECRET=...
CALLBACK_URL=...
```

La key de la API de rutas de la cátedra es la única de las "con valor local" que no sirve en local: con el
valor del compose logística arranca, pero el proveedor contesta 401 y solicitar la planificación da 500.
Por eso en el `.env.example` está entre las que hay que completar.

Esos archivos están fuera del repo. Los valores reales los pide cada uno al grupo, no se mandan por el repo
ni por issues.

## 4. Cliente web

### CSRF (importante para pantallas nuevas)

- CSRF está prendido con el repositorio por defecto de Spring Security (el token vive en la sesión).
- **Todo form que haga POST tiene que usar `th:action`**: Thymeleaf agrega solo el campo oculto `_csrf`.
  Un form con `action="/algo"` a secas, o sin action, no lleva el token y el POST termina rechazado.

  ```html
  <form th:action="@{/donante/algo}" method="post"> ... </form>
  ```

- Los botones con `th:formaction` (o `formaction`) dentro de un form con `th:action` funcionan, porque el token ya está en el form.
- Si un POST llega sin token: con sesión iniciada da 403; sin sesión (lo normal es una página que quedó abierta y se venció) redirige a `/acceso/login?vencida=true`. En el log queda `POST rechazado por CSRF` con la URL, útil para encontrar un form al que le falta el `th:action`.
- Si algún día un `fetch`/XHR hace POST, hay que mandar el token en un header. En ese template:

  ```html
  <meta name="_csrf" th:content="${_csrf.token}">
  <meta name="_csrf_header" th:content="${_csrf.headerName}">
  ```
  ```js
  const token = document.querySelector('meta[name="_csrf"]').content;
  const header = document.querySelector('meta[name="_csrf_header"]').content;
  fetch(url, { method: 'POST', headers: { [header]: token }, body });
  ```

- Los GET no llevan token. El login con Google es todo por GET (ida a Google y vuelta a `/login/oauth2/code/google`), así que no se ve afectado.
- Los forms multipart (subir CSV o fotos) también llevan el token como campo oculto. Si el archivo supera el máximo, el token no llega y el POST se rechaza como CSRF.

### Logout

`/acceso/logout` es un `POST`. En las barras laterales y en la barra de arriba es un form con un botón
que se ve igual que los links. Por GET devuelve 405.

### Sesión

- Al entrar (login común, registro o Google) se cambia el id de sesión, así un id conseguido antes del login no sirve (session fixation).
- Cookie de sesión `HttpOnly` y `SameSite=Lax` (Lax deja pasar la vuelta de Google, que es un GET de otro sitio). En Render se pone `SESSION_COOKIE_SECURE=true`.
- La contraseña ya no se guarda en la sesión.

### Cabeceras

Además de las que pone Spring Security por defecto (`X-Content-Type-Options`, `X-Frame-Options: DENY`,
`Cache-Control`, HSTS en https) sumamos:

- `Content-Security-Policy`: solo se carga lo nuestro, Leaflet desde unpkg, los mapas de OpenStreetMap y la fuente de Google. Si se agrega un recurso de otro dominio hay que sumarlo en `SecurityConfig.CONTENT_SECURITY_POLICY` o el navegador lo bloquea. Lleva `'unsafe-inline'` porque los templates usan scripts y estilos inline.
- `Referrer-Policy: strict-origin-when-cross-origin`.
- `Permissions-Policy`: sin cámara, micrófono, geolocalización ni pagos.

### Mensajes de error

Las excepciones de los callers traen la URL interna del servicio, el status y el body de la API. Eso
ahora va al log y en pantalla se muestra el `message` que mandó la API (las validaciones, por ejemplo
"El usuario ya existe") o un texto genérico (`utils/MensajeError`). Los errores 5xx y los que parecen
técnicos (URLs, SQL, stacktraces) nunca se muestran.

### Rate limiting

- `server.forward-headers-strategy=framework`: detrás del proxy de Render, `getRemoteAddr()` pasa a ser la IP del cliente (de `X-Forwarded-For`) y no la del proxy. `RateLimitFilter` no tiene `@Order`, así que corre después del `ForwardedHeaderFilter`.
- El mapa de contadores se limpia la primera vez que cambia el minuto: solo quedan los clientes del minuto actual (y como mucho 10.000).
- Limitación conocida: `X-Forwarded-For` lo puede mandar el cliente, y el filtro de Spring toma el primer valor. Alguien que lo falsifique en cada pedido puede esquivar el límite por IP. Para el alcance del TP alcanza; la alternativa sería quedarse con la IP que agrega el proxy (la última de la lista).

## 5. Actuator y métricas

- Público en todos los servicios: `/actuator/health`, `/actuator/health/liveness` y `/actuator/health/readiness` (los healthchecks del compose usan readiness y no cambian). Media además tiene su `/health`.
- `/actuator/prometheus` pide basic auth con usuario `prometheus` y la clave `METRICS_PASSWORD`. Sin clave configurada no entra nadie. En los servicios con Spring Security lo resuelve `AccesoMetricas` (common-lib); en media, que no usa Spring Security, `MetricasFilter`.
- Es basic y no bearer porque el `JwtAuthFilter` rechaza cualquier bearer que no sea un JWT nuestro.
- Prometheus lee la clave de `/etc/prometheus/metrics_password`, que arma el compose (`configs.metrics_password`) con `METRICS_PASSWORD`. **Cada job nuevo de `observability/prometheus.yml` tiene que llevar el mismo bloque `basic_auth`**, sino el target queda en 401.
- Probar a mano: `curl -u prometheus:$METRICS_PASSWORD http://localhost:8080/actuator/prometheus`.
- En notificaciones apagamos el health de mail: se conectaba a Gmail en cada consulta y, sin credenciales, daba DOWN todo el servicio.

## 6. Qué hay que rotar

Estos valores estuvieron en el historial de git, así que sacarlos de los archivos no alcanza:

- **Contraseña de aplicación de Gmail** de la cuenta de envío: la tiene que revocar y generar de nuevo el dueño de la cuenta (Cuenta de Google → Seguridad → Contraseñas de aplicaciones) y cargar la nueva en Render y en los `.env` / `~/.donatrack/notificaciones.env` de cada uno.
- **Auth token de Twilio**: lo tiene que rotar el dueño de la cuenta desde la consola de Twilio (el Account SID no cambia, pero también estaba en el repo).
- **Secretos de servicio, `JWT_SECRET`, `N8N_SERVICE_SECRET` y `MEDIA_SERVICE_SECRET`**: los valores del repo quedan solo para desarrollo local. En Render se generan nuevos (por ejemplo `openssl rand -base64 32`) y nunca se reusan los del repo. Si se cambia el de n8n hay que actualizar también el nodo "Pedir token" del workflow.
- **Clave del admin**: en Render `DONATRACK_ADMIN_PASSWORD` tiene que ser una clave propia, no `admin1234`.
