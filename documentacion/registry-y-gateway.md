# Service Registry y API Gateway (bonus Entrega 6)

El bonus pide que los servicios "puedan registrarse a un Service Registry y sean consumidos a través de un API Gateway". Lo resolvimos con dos servicios nuevos y sin tocar la lógica de los que ya teníamos:

| Servicio | Puerto | Qué es |
|---|---|---|
| `discovery-service` | 8761 | Service registry con Eureka (Spring Cloud Netflix). Panel en http://localhost:8761 |
| `gateway-service` | 8090 | API gateway con Spring Cloud Gateway (variante server-webmvc). Rutea a cada servicio por nombre y aplica rate limiting |

Todo es **opcional**: viene apagado por defecto (`EUREKA_ENABLED=false`) y cada servicio sigue andando con las URLs fijas de siempre. En `docker-compose.yml` está prendido.

## Cómo viaja un pedido

```
navegador ──> webClient-service ──> gateway-service ──(lb://donaciones-service)──> donaciones-service
                                          │                                            │
                                          └──── pregunta dónde está ────> discovery-service <── se anota al arrancar
```

1. Cada servicio, al arrancar, se anota en Eureka con su nombre (`spring.application.name`), su host y su puerto, y manda un heartbeat cada 10 segundos.
2. El gateway baja la lista del registry cada 10 segundos. Las rutas apuntan a `lb://<nombre-del-servicio>`, así que el gateway no sabe de antemano dónde está cada servicio: lo resuelve con lo que hay en Eureka (y si hubiera más de una instancia, reparte entre ellas).
3. El webclient, que es la única UI, tiene las URLs de los backends apuntando al gateway (`http://gateway-service:8090/<servicio>`).
4. Entre servicios (donaciones → notificaciones, logística → donaciones, etc.) se siguen usando las URLs directas: no pasan por el gateway para que el rate limit no frene tráfico interno, y los servicios solo se registran, no bajan la lista (`fetch-registry=false`).

Si Eureka no tiene instancias de un servicio (todavía no se anotó, o se apagó el registry con `EUREKA_ENABLED=false`) el gateway usa la URL fija de ese servicio, que lee de las mismas variables que el resto (`*_SERVICE_URL` / `*_SERVICE_HOST`). Eureka siempre tiene prioridad sobre la URL fija.

## Tabla de rutas del gateway

Cada servicio entra por un prefijo igual a su nombre en el registry, y el gateway le saca ese prefijo antes de mandarle el pedido (`StripPrefix=1`). Así no choca con ningún path que ya existía y los servicios no se enteran de que hay un gateway adelante.

| Prefijo en el gateway | Destino | Ejemplo |
|---|---|---|
| `/auth-service/**` | `lb://auth-service` | `/auth-service/auth/login` → `auth-service /auth/login` |
| `/donaciones-service/**` | `lb://donaciones-service` | `/donaciones-service/graphql` → `donaciones-service /graphql` |
| `/notificaciones-service/**` | `lb://notificaciones-service` | `/notificaciones-service/destinatarios` → `/destinatarios` |
| `/incentivos-service/**` | `lb://incentivos-service` | `/incentivos-service/incentivos-service/...` → `/incentivos-service/...` (sus controllers ya tenían ese prefijo) |
| `/logistica-service/**` | `lb://logistica-service` | `/logistica-service/api/webhook` → `/api/webhook` |
| `/media-service/**` | `lb://media-service` | `/media-service/health` → `/health` |

El header `Authorization` pasa tal cual: la validación del JWT sigue en cada servicio con `@PreAuthorize`, el gateway no decide permisos. Las subidas de archivos (multipart) pasan sin que el gateway las abra. El `webClient-service` también se anota en Eureka pero no tiene ruta: es la entrada de los usuarios, no algo que se consuma por el gateway.

## Rate limiting en el gateway

- Un "balde de fichas" por IP de cliente, en memoria (sin Redis): cada IP arranca con `GATEWAY_RATE_LIMIT_BURST` fichas, cada pedido gasta una y se recargan a `GATEWAY_RATE_LIMIT_REQUESTS_PER_MINUTE` por minuto. Sin fichas responde **429** con `Retry-After` (segundos hasta la próxima ficha).
- `/actuator/**` no cuenta (health checks y scrape de Prometheus).
- La IP sale de `X-Forwarded-For`, pero Tomcat solo le cree a ese header si el que se conecta es un proxy de una red interna (10.x, 172.16-31.x, 192.168.x, 127.x, etc.): recorre la lista de derecha a izquierda salteando proxies internos y se queda con la primera IP pública. Así un cliente no puede esquivar el límite inventándose el header. Si hiciera falta confiar en otra red: `SERVER_TOMCAT_REMOTEIP_INTERNALPROXIES` (regex).
- El webclient agrega a `X-Forwarded-For` la IP del usuario cuando llama a los backends; sin eso todos los usuarios llegarían al gateway con la IP del webclient y compartirían el límite.
- Los rechazos se cuentan en la métrica `gateway_rate_limit_rechazos_total` (Prometheus scrapea al gateway).

El webclient sigue teniendo su propio límite por usuario (`RATE_LIMIT_REQUESTS_PER_MINUTE`, 120 pedidos por minuto). El del gateway es más alto porque cada página hace varios pedidos a los backends.

## Por qué estas herramientas

- **Eureka** porque viene en Spring Cloud (que ya usábamos por el BOM), se levanta como un Spring Boot más, tiene panel web y no suma infraestructura (Consul o Zookeeper son otro proceso que operar).
- **Gateway server-webmvc y no server-webflux**: todos nuestros servicios son servlet (Tomcat, filtros de servlet, hilos virtuales). Con la variante webmvc el gateway es igual al resto, el rate limit es un filtro de servlet como el del webclient, y el rate limiter que trae la variante webflux necesita Redis.
- **Prefijo por nombre de servicio** en vez de rutas por path de negocio: no hay que mantener la lista de paths de cada servicio en el gateway y no hay choques (`/api/webhook` de logística y un futuro `/api/...` de otro servicio no se pisan).
- **Autopreservación de Eureka apagada**: somos una instancia por servicio; con la autopreservación prendida un servicio caído seguiría figurando como vivo y el gateway le seguiría mandando pedidos.

## Variables de entorno

| Variable | Quién la usa | Para qué | Default |
|---|---|---|---|
| `EUREKA_ENABLED` | los 7 servicios y el gateway | prende el registro en Eureka (en el gateway, también la búsqueda) | `false` (en compose `true`) |
| `EUREKA_URL` | los 7 servicios y el gateway | URL del registry | `http://localhost:8761/eureka/` |
| `EUREKA_INSTANCE_HOSTNAME` | los 7 servicios, gateway y discovery | host con el que se anota cada servicio (tiene que resolverse desde el gateway) | `localhost` |
| `EUREKA_PREFER_IP` | los 7 servicios y el gateway | anotarse con la IP privada en vez del host | `false` |
| `EUREKA_SELF_PRESERVATION` | discovery-service | autopreservación de Eureka | `false` |
| `*_SERVICE_URL` (`AUTH_`, `DONACIONES_`, `NOTIFICACIONES_`, `INCENTIVOS_`, `LOGISTICA_`, `MEDIA_`) | servicios que llaman a otros, webclient y gateway (URL fija) | URL completa de cada servicio | si no está, se arma con `*_SERVICE_HOST` |
| `*_SERVICE_HOST` | ídem | host solo (lo que pasa el blueprint de Render); se arma `http://<host>:<puerto>` | `localhost` |
| `GATEWAY_RATE_LIMIT_ENABLED` | gateway | prende/apaga el rate limit | `true` |
| `GATEWAY_RATE_LIMIT_REQUESTS_PER_MINUTE` | gateway | recarga de fichas por minuto, por IP | `1200` |
| `GATEWAY_RATE_LIMIT_BURST` | gateway | ráfaga máxima por IP | `200` |
| `GATEWAY_CONNECT_TIMEOUT` / `GATEWAY_READ_TIMEOUT` | gateway | timeouts hacia los servicios | `5s` / `60s` |
| `OTEL_EXPORTER_OTLP_TRACES_ENDPOINT` | gateway | a dónde mandar las trazas (igual que el resto) | `http://alloy:4318/v1/traces` |

El gateway propaga el `traceparent`, así que en Tempo se ve el salto webclient → gateway → servicio. Las consultas al registry y los heartbeats no se trazan (serían una traza suelta cada 10 segundos). El discovery-service no manda trazas por lo mismo; sí expone `/actuator/prometheus`.

## Levantarlo

Con Docker Compose ya queda todo conectado:

```bash
docker compose up --build -d
```

- Panel de Eureka: http://localhost:8761 (tienen que figurar los 7 servicios y el gateway).
- Gateway: http://localhost:8090, por ejemplo `curl http://localhost:8090/media-service/health`.
- Para levantar sin registry: `EUREKA_ENABLED=false docker compose up -d`. El webclient sigue pasando por el gateway y el gateway usa las URLs directas.

Desde IntelliJ o Maven no hace falta nada: sin `EUREKA_ENABLED` cada servicio arranca como antes y el webclient habla directo con `localhost`.

## En Render

En Render el registry y el gateway son opcionales: cada uno es un servicio más que se paga aparte, así que la idea es desplegar sin ellos y que los servicios se encuentren con `*_SERVICE_HOST` (el host interno que pasa el blueprint con `fromService`). Eso ya funciona sin cambios porque `EUREKA_ENABLED` viene en `false`.

Si se quisieran sumar:

1. `discovery-service` y `gateway-service` como **private services** (no necesitan URL pública; el webclient les habla por la red privada).
2. En los 7 servicios y el gateway: `EUREKA_ENABLED=true`, `EUREKA_URL=http://<host interno del discovery>:8761/eureka/` y `EUREKA_PREFER_IP=true` (se anotan con su IP privada, que es alcanzable dentro de la red privada de Render; la alternativa es pasar `EUREKA_INSTANCE_HOSTNAME` con el host interno de cada uno).
3. En el webclient, las URLs de los backends apuntando al gateway: `DONACIONES_SERVICE_URL=http://<host interno del gateway>:8090/donaciones-service`, y así con los seis.
4. En el gateway, los `*_SERVICE_HOST` de cada servicio como respaldo por si Eureka todavía no los tiene.

Los puertos no cambian (cada servicio escucha en el suyo y con ese se anota). Si algún servicio del plan gratuito se duerme por inactividad, deja de mandar heartbeats y Eureka lo saca en menos de un minuto; cuando despierta se vuelve a anotar solo.

## Lo que no cubre

- Una sola instancia de cada cosa: Eureka sin réplicas y el rate limit en memoria del gateway (si hubiera dos gateways, cada uno lleva su propia cuenta).
- Las llamadas entre servicios no pasan por el registry; se podría sumar un cliente con balanceo (`lb://`) cuando haya más de una instancia de algún servicio.
