# Observabilidad y monitoreo de DonaTrack

Esta carpeta tiene la configuración de las herramientas que usamos para ver qué pasa adentro de los servicios (métricas, logs y trazas) y para que el sistema se recupere solo cuando un servicio se cae o se cuelga (requerimientos 2 y 3 de la Entrega 6).

Todo se levanta con el `docker-compose.yml` de la raíz. Si ya tenían el stack levantado, alcanza con:

```bash
docker compose up -d --build
```

(el `--build` hace falta una vez porque cambiaron las `application.properties` de los servicios).

---

## Qué hay y dónde mirar

| Componente | Para qué lo usamos | Dónde se ve |
|---|---|---|
| Prometheus | Lee cada 15 s el `/actuator/prometheus` de cada servicio y guarda las métricas (7 días) | http://localhost:9090 |
| Loki | Guarda los logs de todos los contenedores | desde Grafana (Explore o dashboard) |
| Tempo | Guarda las trazas distribuidas (OpenTelemetry) | desde Grafana (Explore o dashboard) |
| Alloy | Lee los logs de Docker y los manda a Loki; recibe las trazas OTLP de los servicios (4317/4318) y las manda a Tempo | no expone puertos |
| Grafana | Dashboard, exploración y alertas | http://localhost:3000 (usuario y contraseña de `GRAFANA_ADMIN_USER` / `GRAFANA_ADMIN_PASSWORD`) |
| autoheal | Reinicia los contenedores que quedan `unhealthy` | `docker compose logs -f autoheal` |

Archivos:

```
observability/
├── alloy.alloy                      # logs de docker -> loki, trazas otlp -> tempo
├── prometheus.yml                   # a quién scrapea prometheus
├── loki-config.yaml / tempo-config.yaml
├── grafana-datasources.yaml         # datasources + links entre logs, trazas y métricas
└── grafana/
    ├── dashboards/donatrack-servicios.json
    └── provisioning/
        ├── dashboards/donatrack.yaml       # carga los json de dashboards/
        └── alerting/
            ├── reglas.yaml                 # reglas de alerta
            └── notificaciones.yaml         # contact points y a dónde van
```

El dashboard y las alertas se cargan desde estos archivos al arrancar Grafana (provisioning). Si se cambian desde la UI no se guardan: hay que editar el archivo y reiniciar Grafana (`docker compose restart grafana`).

---

## Qué medimos

### Métricas (Prometheus)

Cada servicio Spring Boot expone `/actuator/prometheus` (Micrometer). Todas las métricas tienen el label `job` (nombre del servicio en el compose) y el tag `application` (el `spring.application.name`), que agregamos con `management.metrics.tags.application`.

- **HTTP**: `http_server_requests_seconds_*` con `method`, `uri`, `status`, `outcome`. Para poder calcular el p95 por endpoint configuramos buckets fijos (`management.metrics.distribution.slo.http.server.requests=25ms,...,10s`). No usamos el histograma completo de Micrometer porque genera unos 70 buckets por endpoint y status, y en el free tier de Grafana Cloud nos pasábamos del límite de series.
- **JVM**: heap (`jvm_memory_used_bytes`), pausas de GC (`jvm_gc_pause_seconds`), threads (`jvm_threads_live_threads`), CPU (`process_cpu_usage`) y la hora de arranque (`process_start_time_seconds`, la usamos para detectar reinicios).
- **Bases de datos**: pool de Hikari para MySQL (`hikaricp_connections_active`, `hikaricp_connections_pending`) y pool del driver de MongoDB en logística (`mongodb_driver_pool_*`).
- **RabbitMQ**: mensajes publicados, consumidos y rechazados por cada cliente (`rabbitmq_published_total`, `rabbitmq_consumed_total`, `rabbitmq_rejected_total`) y lo que procesan los `@RabbitListener` por cola (`spring_rabbitmq_listener_seconds_count`).
- **Logs como métrica**: `logback_events_total{level="error"}` cuenta los errores logueados.
- **Disponibilidad**: `up` (1 si Prometheus pudo leer el servicio, 0 si no).

### Logs (Loki)

Alloy lee el stdout de todos los contenedores por el socket de Docker y les pone estos labels:

| Label | Ejemplo | De dónde sale |
|---|---|---|
| `service` | `donaciones-service` | nombre del servicio en el compose |
| `container` | `2026-tpa-...-donaciones-service-1` | nombre del contenedor |
| `compose_project` | `2026-tpa-mi-no-grupo-01` | proyecto del compose |
| `level` | `ERROR`, `WARN`, `INFO` | se saca de la línea de Spring (solo servicios `*-service`) |
| `job` | `docker` | fijo |

Además, de cada línea de Spring se sacan `trace_id` y `span_id` como *structured metadata* (no como label, porque cada request crearía un stream nuevo) y las líneas de un stack trace se juntan con la línea del error en un solo registro.

Consultas útiles en Explore (datasource Loki):

```logql
{service="donaciones-service"}
{service="donaciones-service", level="ERROR"}
{job="docker"} | trace_id="<trace id>"          # todos los logs de un request, en todos los servicios
{service="autoheal"}                            # qué contenedores reinició autoheal
```

### Trazas (Tempo)

Los servicios mandan las trazas por OTLP a Alloy (`OTEL_EXPORTER_OTLP_TRACES_ENDPOINT`) y Alloy las reenvía a Tempo, con un span por cada request HTTP que atienden (y sus consultas). En Explore (Tempo) se puede buscar con TraceQL, por ejemplo `{resource.service.name="donaciones-service" && status = error}`.

Pendiente: hoy cada servicio arma su propia traza. Los clientes HTTP entre servicios se crean con `new RestTemplate(...)`, `WebClient.builder()` y `RestClient.builder()` estáticos, que no mandan el header `traceparent`, así que un request que pasa por el cliente web, auth y donaciones queda en tres trazas separadas. Para tener una sola traza de punta a punta hay que construirlos con los builders que inyecta Spring (`RestTemplateBuilder`, `WebClient.Builder`, `RestClient.Builder`) y, para Rabbit, activar `spring.rabbitmq.template.observation-enabled` y `spring.rabbitmq.listener.simple.observation-enabled`. Lo de abajo ya queda listo para cuando eso esté.

---

## Cómo se relacionan métricas, logs y trazas

Spring imprime el traceId en cada línea de log:

```
2026-12-09T10:00:01.456Z ERROR 1 --- [donaciones-service] [nio-8080-exec-2] [45c00d...e2d3c-7f5601a2b3c4d5e6] o.a.c.c.C.[.[.[/].[dispatcherServlet] : ...
```

Con eso armamos los saltos entre las tres señales (configurados en `grafana-datasources.yaml`):

- **Log → traza**: al abrir el detalle de una línea en Loki aparece el link *Ver traza en Tempo* (derived field sobre el traceId).
- **Traza → logs**: desde un span, *Logs for this span* busca en Loki todas las líneas con ese traceId, en todos los servicios (no filtra por servicio, así cuando la traza cruce varios se ven todos juntos).
- **Traza → métricas**: desde un span se ven los pedidos por segundo y el p95 del servicio (usa `service.name` = tag `application`).
- **Métrica → traza**: en el panel *Latencia p95 por servicio* aparecen puntitos (exemplars); cada uno es un request real y abre su traza. Para eso Prometheus corre con `--enable-feature=exemplar-storage`.

---

## Dashboard "DonaTrack - Servicios"

URL: http://localhost:3000/d/donatrack-servicios (carpeta *DonaTrack*).

Arriba hay un filtro **Servicio** que sale de los `job` de Prometheus, así que cualquier servicio nuevo que se agregue a `prometheus.yml` aparece solo. También hay filtros de nivel y texto para el panel de logs.

| Fila | Paneles |
|---|---|
| Estado de los servicios | servicios caídos, estado de cada uno (click para filtrar), reinicios en el período |
| Tráfico HTTP | pedidos por segundo, % de 5xx, p95 por servicio (con exemplars), tabla de endpoints con p95, pedidos/s y cantidad de 5xx |
| JVM | heap, tiempo en GC, threads, CPU |
| Bases de datos y RabbitMQ | conexiones de Hikari, pool de Mongo, mensajes de Rabbit, listeners por cola, errores logueados por minuto |
| Logs y trazas | logs del servicio elegido, últimas trazas y trazas con error |

Los reinicios (naranja) y las acciones de autoheal (rojo) se marcan como anotaciones verticales en todos los gráficos.

Los datasources del dashboard son variables (*Métricas*, *Logs*, *Trazas*), así el mismo JSON se puede importar en Grafana Cloud y elegir ahí sus datasources.

---

## Alertas

Están en Grafana (Alerting > Alert rules, carpeta *DonaTrack*). Se evalúan cada 30 s.

| Regla | Condición | Durante | Severidad |
|---|---|---|---|
| Servicio caido | `up == 0` (Prometheus no puede leer el servicio) | 1 min | critical |
| Muchos errores 5xx | más del 5% de los requests de un servicio terminaron en 5xx en los últimos 5 min (solo si hubo al menos 3 requests por minuto) | 2 min | warning |
| Latencia p95 alta | p95 de los requests del servicio mayor a 1 s (ventana de 5 min, sin contar `/actuator`) | 5 min | warning |
| Servicio reiniciado | `process_start_time_seconds` cambió en los últimos 15 min (crash, autoheal o redeploy) | inmediato | warning |
| Contenedor unhealthy reiniciado por autoheal | apareció en Loki un log de autoheal `found to be unhealthy` en los últimos 10 min | inmediato | warning |

### A dónde llegan

Hay dos contact points y se elige uno con `ALERT_CONTACT_POINT`:

- `donatrack-email` (por defecto): manda un mail a `ALERT_EMAIL_TO`. Necesita SMTP: `GF_SMTP_ENABLED=true`, `GF_SMTP_HOST`, `GF_SMTP_USER`, `GF_SMTP_PASSWORD`, `GF_SMTP_FROM_ADDRESS`. Con Gmail hay que usar una contraseña de aplicación.
- `donatrack-webhook`: hace un POST con el JSON de la alerta (formato webhook de Grafana) a `ALERT_WEBHOOK_URL`, por ejemplo un webhook de n8n que después avise por donde queramos.

En local, sin SMTP configurado, el mail no sale (Grafana deja un error `SMTP not configured` en su log) y las alertas solo se ven en la UI. Las credenciales van en un `.env` o en variables de entorno, nunca en el repo.

---

## Autorestart

Tenemos dos mecanismos que se complementan:

1. **El proceso se muere** (excepción no manejada, OOM, `kill`): todos los contenedores tienen `restart: unless-stopped`, así que Docker los vuelve a levantar solo. Esto ya estaba para los servicios y lo sumamos para MySQL, RabbitMQ, MongoDB y RustFS.
2. **El proceso sigue vivo pero no responde** (JVM colgada, deadlock, pool agotado): Docker no hace nada, porque la restart policy solo mira si el proceso terminó. Para eso cada servicio tiene un healthcheck contra `/actuator/health/readiness` y agregamos **autoheal** (`willfarrell/autoheal:1.2.0`), que cada 10 s le pregunta a Docker qué contenedores con el label `autoheal=true` están `unhealthy` y los reinicia (espera 10 s a que cierren y si no, los mata).

Tiempos con la configuración actual: el healthcheck corre cada 15 s con timeout de 3 s y marca `unhealthy` después de 5 fallas seguidas, o sea ~75 s; autoheal lo detecta en hasta 10 s más y el servicio tarda ~30-40 s en volver a estar listo.

Solo los servicios de la aplicación tienen `autoheal=true`. A las bases y a Rabbit no los reiniciamos por healthcheck porque un arranque lento (recuperación de MySQL, por ejemplo) se podría confundir con un cuelgue y entrar en loop. Los servicios nuevos que se agreguen al compose tienen que tener healthcheck y el label `autoheal: "true"` para entrar en esta política.

El readiness de los servicios no incluye a la base ni a Rabbit: si se cae MySQL, los servicios siguen "sanos" y no se reinician en cadena. Ese caso lo vemos con las alertas de 5xx y latencia.

---

## Demo para la exposición

Antes: tener abierto el dashboard (http://localhost:3000/d/donatrack-servicios) y en otra pestaña Alerting > Alert rules.

### 1. Se muere un proceso y Docker lo levanta

```bash
docker compose exec donaciones-service bash -c 'kill 1'
docker compose ps donaciones-service      # Restarting / starting y al rato healthy
```

En el dashboard aparece la marca naranja de reinicio, el contador *Reinicios en el período* sube y la alerta *Servicio reiniciado* pasa a Firing.

Ojo: `docker compose stop`, `docker compose kill` o `docker kill` cuentan como parada manual y Docker **no** lo vuelve a levantar (lo probamos). Para simular un crash hay que matar el proceso desde adentro, como arriba.

### 2. Se cuelga un proceso y autoheal lo reinicia

Congelamos la JVM con `SIGSTOP`: el proceso sigue existiendo pero no atiende requests, igual que un cuelgue real.

```bash
PID=$(docker inspect -f '{{.State.Pid}}' $(docker compose ps -q donaciones-service))
docker run --rm --pid=host alpine:3.20 kill -STOP "$PID"

docker compose ps donaciones-service      # healthy -> unhealthy (~75 s)
docker compose logs -f autoheal           # "... found to be unhealthy - Restarting container now"
```

Usamos un contenedor auxiliar con `--pid=host` porque en Docker Desktop los procesos viven dentro de la VM y no se ven desde la Mac/Windows, y desde adentro del contenedor no se le pueden mandar señales de stop al PID 1.

Qué se ve: el servicio deja de aparecer OK en el dashboard (Prometheus no puede leerlo) y la alerta *Servicio caido* pasa a Pending y en general llega a Firing; después autoheal lo reinicia (marca roja en el dashboard y alerta *Contenedor unhealthy reiniciado por autoheal*) y el servicio vuelve solo, sin que nadie toque nada. Todo el ciclo tarda unos 2 minutos.

### 3. Se cae una dependencia: alertas de 5xx y latencia

```bash
docker compose stop mysql
for i in $(seq 1 20); do
  curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:8085/auth/login \
    -H 'Content-Type: application/json' -d '{"username":"demo","contrasena":"demo"}' &
done; wait                                  # cada uno tarda hasta ~30 s (timeout de Hikari) y devuelve 500
docker compose start mysql
```

En el dashboard sube el % de 5xx y el p95 de auth-service, en *Hikari* se ven requests esperando conexión, y en los logs (filtro nivel ERROR) aparece el error de conexión con el link a la traza. A los 2 minutos dispara *Muchos errores 5xx*. autoheal no reinicia auth-service porque el servicio está sano: el problema es la base.

---

## En Render con Grafana Cloud

En Render no hay docker compose ni acceso al socket de Docker, así que autoheal y la recolección de logs de Alloy no aplican tal cual. Lo que cambia:

**Autorestart.** En cada web service se configura el *Health Check Path* (`healthCheckPath: /actuator/health/readiness` en `render.yaml`). Según la documentación de Render (https://render.com/docs/health-checks): el chequeo es exitoso si responde 2xx/3xx en menos de 5 s; después de 15 s de fallas seguidas deja de mandarle tráfico a la instancia y después de 60 s la reinicia sola. En un deploy no pasa tráfico a la versión nueva hasta que el health check da bien. Es la misma política que autoheal, la hace la plataforma. Dos cosas a verificar:

- Los *private services* solo tienen chequeo TCP (que el puerto acepte conexiones). Una JVM congelada puede seguir aceptando conexiones TCP, así que ahí un cuelgue no se detectaría: conviene que los servicios que queremos vigilar sean web services o que algo externo pegue al readiness.
- La documentación de Render dice que maneja el ciclo de vida de las instancias y registra un evento *Instance failed* cuando la app termina inesperadamente, pero no dice explícitamente que la reinicie siempre: hay que probarlo matando el proceso en el entorno real.

**Métricas y trazas.** La idea es correr un Alloy como private service en Render que:

- scrapee `http://<servicio>:<puerto>/actuator/prometheus` de cada servicio por la red privada y mande todo a Grafana Cloud con `prometheus.remote_write` (usar como nombre de job el mismo nombre del servicio, así el dashboard funciona igual);
- reciba OTLP en 4318 y lo reenvíe al OTLP gateway de Grafana Cloud. En los servicios solo cambia `OTEL_EXPORTER_OTLP_TRACES_ENDPOINT=http://<alloy>:4318/v1/traces`.

Las credenciales de Grafana Cloud (URL, usuario y token) van como variables de entorno secretas en Render, nunca en el repo.

**Logs.** Render los muestra en su dashboard. Para tenerlos en Loki hay que configurar un *Log Stream* de Render (syslog con TLS) hacia un receptor, por ejemplo un Alloy con `loki.source.syslog` expuesto con TLS. Esto falta probarlo.

**Dashboard y alertas.** El JSON del dashboard se importa en Grafana Cloud (Dashboards > Import) y se eligen los datasources de Cloud en las variables *Métricas*, *Logs* y *Trazas*. Las reglas de `reglas.yaml` usan los uid `prometheus` y `loki` de los datasources locales: en Cloud hay que cambiar esos uid por los de los datasources de Cloud (o crear las reglas desde la UI copiando las consultas). Grafana Cloud ya trae envío de mails, no hace falta SMTP propio.

---

## Variables de entorno

Todas tienen un valor por defecto que sirve en local.

| Variable | Dónde | Para qué | Por defecto |
|---|---|---|---|
| `ALERT_CONTACT_POINT` | grafana | contact point de las alertas (`donatrack-email` o `donatrack-webhook`) | `donatrack-email` |
| `ALERT_EMAIL_TO` | grafana | destinatarios del mail de alertas (separados por `;`) | `alertas@donatrack.local` |
| `ALERT_WEBHOOK_URL` | grafana | URL a la que se manda el POST de las alertas | `http://localhost:9/sin-configurar` (no se usa salvo que se elija el webhook) |
| `GF_SMTP_ENABLED` | grafana | habilita el envío de mails | `false` |
| `GF_SMTP_HOST` | grafana | servidor SMTP `host:puerto` | `smtp.gmail.com:587` |
| `GF_SMTP_USER` / `GF_SMTP_PASSWORD` | grafana | usuario y contraseña SMTP | vacíos |
| `GF_SMTP_FROM_ADDRESS` | grafana | remitente de los mails | `alertas@donatrack.local` |
