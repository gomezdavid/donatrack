# Transactional Outbox para los eventos de notificación

Bonus de la Entrega 6: *"implementar el patrón Transactional Outbox para asegurar la persistencia confiable de los eventos de notificación que se generen inmediatamente luego de una operación de escritura transaccional en el sistema"*.

## El problema: la doble escritura

Cuando se da de alta un donante, donaciones hace dos cosas que tienen que ir juntas:

1. guardar el donante en su base (MySQL), y
2. avisarle a notificaciones que existe un destinatario nuevo y que le mande el mail con sus credenciales.

Antes eso eran dos escrituras independientes: el `save` en la base y un `POST` HTTP a notificaciones. No hay forma de hacerlas atómicas:

- Si notificaciones estaba caído, el `POST` fallaba. Donaciones guardaba el pedido en un `Set` en memoria y un job lo reintentaba cada 10 minutos. Si donaciones se reiniciaba, ese `Set` se perdía, y el error nunca quedaba en el log.
- Si la transacción hacía rollback después del `POST` (por ejemplo, fallaba una fila al final de un CSV), el mail ya había salido para un donante que no existe.
- En incentivos era peor: si el `POST` fallaba se imprimía el error y el aviso de "completaste una misión" se perdía.

## La solución

El evento no se manda: se **guarda en una tabla de la misma base, dentro de la misma transacción** que el cambio de negocio. Después, un proceso aparte (el *relay*) lee esa tabla y publica los eventos en RabbitMQ. Del otro lado, notificaciones los consume.

```mermaid
flowchart LR
    subgraph donaciones [donaciones-service]
        A[DonanteServiceImpl.create] -->|misma transacción| B[(donante)]
        A -->|misma transacción| C[(outbox_eventos)]
        D[OutboxRelay cada 2 s] -->|SELECT ... FOR UPDATE SKIP LOCKED| C
    end
    D -->|publish + confirm| E{{exchange eventos}}
    E -->|donaciones.notificacion / incentivos.notificacion| F[[notificaciones.outbox.queue]]
    F --> G[OutboxEventListener]
    G -->|misma transacción| H[(eventos_procesados)]
    G --> I[DestinatarioService / NotificacionesService]
    F -. rechazados .-> J{{eventos.dlx}} -.-> K[[notificaciones.outbox.dlq]]
```

Con esto:

- **Si la transacción hace rollback, no queda ningún evento.** Si hace commit, quedan todos. El cambio de negocio y el aviso son atómicos porque están en la misma base.
- **Si RabbitMQ o notificaciones están caídos, no se pierde nada**: los eventos esperan en la tabla (o en la cola) y salen solos cuando vuelven.
- **El usuario no espera**: el alta responde sin depender de que notificaciones esté arriba.

El que escribe el evento es `OutboxService.registrar`, con `@Transactional(propagation = MANDATORY)`: si alguien lo llama fuera de una transacción, explota en vez de dejar un evento suelto. Por eso pasamos a transaccionales los métodos que generan avisos: `DonanteServiceImpl.create` y `notificarInactivos`, `BeneficiarioServiceImpl.create`, `DonacionServiceImpl.updateEstadoSubDonacion` (en donaciones; `NecesidadServiceImpl.asignarSubDonacion` y el importador ya lo eran) y `DonanteServiceImpl.registrarEventoDonacion` (en incentivos).

`NotificacionClient` (en donaciones y en incentivos) conserva sus métodos, así que los servicios que lo usan no cambiaron. Lo que cambió es que ya no hace HTTP: arma el evento y lo deja en el outbox.

## Qué servicios lo usan

| Servicio | Eventos que genera | Routing key |
|---|---|---|
| donaciones | alta de destinatario (donante, entidad beneficiaria, donantes importados por CSV); mensajes de bienvenida, credenciales, asignación, recepción e inactividad | `donaciones.notificacion` |
| incentivos | mensajes de misión completada y de subida de categoría | `incentivos.notificacion` |
| logística | ninguno (ver más abajo por qué) | — |

Los endpoints HTTP de notificaciones (`POST /destinatarios`, `POST /notificaciones`, etc.) siguen funcionando igual: los usan el cliente web y autenticación.

## Tablas

### `outbox_eventos` (en la base de donaciones y en la de incentivos, cada uno la suya)

| Columna | Tipo | Para qué |
|---|---|---|
| `id` | bigint autoincremental, PK | orden de publicación |
| `evento_id` | varchar(36), único | UUID del evento; viaja como `messageId` y es lo que usa notificaciones para no procesarlo dos veces |
| `tipo` | varchar(40) | `DESTINATARIO_REGISTRADO` o `NOTIFICACION_SOLICITADA` |
| `agregado` | varchar(60) | a quién se refiere, `destinatario:<id>`; los de un mismo agregado salen en orden |
| `payload` | text | el JSON que se publica, serializado al guardar |
| `estado` | varchar(20) | `PENDIENTE`, `ENVIADO` o `FALLIDO` |
| `intentos` | int | intentos de publicación fallidos |
| `proximo_intento` | datetime | desde cuándo el relay lo puede volver a tomar |
| `ultimo_error` | varchar(1000) | por qué falló el último intento |
| `fecha_creacion` / `fecha_envio` | datetime | cuándo se generó y cuándo Rabbit lo confirmó |

Índices: `(estado, proximo_intento, id)` para la consulta del relay y `(agregado, estado, id)` para el control de orden.

### `eventos_procesados` (en la base de notificaciones)

| Columna | Tipo | Para qué |
|---|---|---|
| `evento_id` | varchar(64), PK | el `messageId` del evento |
| `tipo` | varchar(40) | tipo del evento |
| `origen` | varchar(60) | servicio que lo publicó (`appId` del mensaje) |
| `fecha_procesado` | datetime | cuándo se procesó |

Las dos tablas las crea Hibernate (`ddl-auto=update`).

## Los eventos

Cada mensaje lleva el payload en JSON y estas propiedades AMQP:

| Propiedad | Valor |
|---|---|
| `message_id` | `evento_id` del outbox |
| `type` | `DESTINATARIO_REGISTRADO` o `NOTIFICACION_SOLICITADA` |
| `app_id` | servicio que lo publica (`donaciones-service`, `incentivos-service`) |
| `delivery_mode` | persistente (sobrevive a un reinicio de Rabbit) |
| header `agregado` | `destinatario:<id>` |

Los payloads tienen el mismo formato que los requests HTTP de notificaciones, así que reusamos sus DTOs:

```json
// DESTINATARIO_REGISTRADO (DestinatarioRequest)
{"usuarioId": 42,
 "contactos": [{"medioNotificacion": "EMAIL", "identificador": "ana@mail.com"}],
 "contactoPredeterminado": {"medioNotificacion": "EMAIL", "identificador": "ana@mail.com"}}

// NOTIFICACION_SOLICITADA (NotificacionRequest); el asunto es opcional
{"destinatarioId": 42, "mensaje": "Se asignaron 3 kg de arroz ...", "asunto": "Se asignó una donación"}
```

## Exchange y colas

| Elemento | Tipo | Lo declara | Detalle |
|---|---|---|---|
| `eventos` | direct exchange, durable | todos (ya existía) | el mismo que usa logística |
| `notificaciones.outbox.queue` | cola durable | notificaciones | enlazada a `eventos` con `donaciones.notificacion` e `incentivos.notificacion`; `x-single-active-consumer`; dead letter a `eventos.dlx` |
| `eventos.dlx` | direct exchange, durable | notificaciones | exchange de dead letters |
| `notificaciones.outbox.dlq` | cola durable | notificaciones | los eventos que no se pudieron procesar |

Usamos **una sola cola** para los dos tipos de evento a propósito: Rabbit entrega en el orden en que se publicó, y el alta de un destinatario tiene que llegar antes que sus mensajes.

## El relay

`OutboxRelay` (lo dispara `OutboxRelayJob` cada `donatrack.outbox.intervalo-ms`, 2 segundos por defecto):

1. En una transacción toma hasta 100 eventos `PENDIENTE` cuyo `proximo_intento` ya pasó, ordenados por `id`, con `SELECT ... FOR UPDATE SKIP LOCKED`. Si hay dos instancias de donaciones, cada una se lleva filas distintas y ninguna se queda esperando a la otra: nunca se publica dos veces el mismo evento por correr en paralelo.
2. Publica cada uno y **espera la confirmación de Rabbit** (*publisher confirms*, `publisher-confirm-type=correlated`). Con `mandatory=true`, si ninguna cola recibió el mensaje (por ejemplo, notificaciones nunca arrancó y la cola no existe) vuelve como *returned* y se toma como error. Recién con la confirmación se marca `ENVIADO`.
3. Si un evento falla, se le suma un intento, se guarda el error y se corta el lote: casi siempre el problema es Rabbit y los demás fallarían igual. Los que no se intentaron siguen pendientes sin sumar intentos.
4. Si el lote salió completo, vuelve a tomar otro sin esperar (útil después de importar un CSV grande).

Una vez por día (3:30) borra los `ENVIADO` de más de 7 días y avisa en el log si hay `FALLIDO`.

### Orden: el alta del destinatario antes que sus mensajes

Lo garantizamos en tres capas:

1. **En el relay, por agregado**: un evento no se publica si hay otro anterior del mismo `destinatario:<id>` que todavía no salió (porque está esperando su reintento o porque lo tiene tomado otra instancia). Si el alta falla, sus mensajes esperan.
2. **En Rabbit**: una sola cola, así que lo que se publicó primero se entrega primero; y `x-single-active-consumer` con un consumidor por instancia, así que aunque haya varias réplicas de notificaciones se procesa de a uno y en orden.
3. **En notificaciones**: si igual llega un mensaje para un destinatario que no existe (por ejemplo, incentivos manda algo para un donante cuyo alta todavía está en el outbox de donaciones), `enviar` tira `ResourceNotFoundException`, que se reintenta con espera. Si el destinatario no aparece, el evento termina en la DLQ: no se pierde.

### Política de reintentos del relay

| Intento fallido | Espera hasta el próximo |
|---|---|
| 1 | 2 s |
| 2 | 4 s |
| 3 | 8 s |
| ... | se duplica |
| 9 en adelante | 5 min (tope) |
| 20 | queda `FALLIDO` |

Con los valores por defecto un evento aguanta algo más de una hora de Rabbit caído antes de quedar `FALLIDO`. Un `FALLIDO` no se borra ni se reintenta solo: queda en la tabla con su error para revisarlo. Para volver a mandarlo:

```sql
UPDATE outbox_eventos SET estado = 'PENDIENTE', intentos = 0, proximo_intento = NOW() WHERE estado = 'FALLIDO';
```

Cada fallo se loguea: `WARN` por intento (con el número de intento, el próximo horario y la causa) y `ERROR` cuando queda `FALLIDO`.

## El consumidor en notificaciones

`OutboxEventListener` escucha `notificaciones.outbox.queue` y le pasa el mensaje a `EventoNotificacionServiceImpl.procesar`, que corre en **una transacción**:

1. Si el `evento_id` ya está en `eventos_procesados`, se descarta (llegó repetido) y no se manda nada.
2. Si no, lo inserta **primero** (con `saveAndFlush`). Si el mismo evento llega a la vez por otro lado, la clave primaria frena al segundo acá, antes de mandar el mail.
3. Según el `type`: `DESTINATARIO_REGISTRADO` da de alta el destinatario si no existe (si existe no se pisa: el usuario pudo haber cambiado sus contactos desde el cliente web) y `NOTIFICACION_SOLICITADA` manda la notificación con su asunto.

Si algo falla, el rollback deshace también la marca de procesado, así el reintento lo vuelve a procesar.

### Por qué hace falta la deduplicación

El relay garantiza **al menos una entrega**, no exactamente una. Si donaciones se cae justo después de que Rabbit confirmó y antes del commit, el evento sigue `PENDIENTE` y sale de nuevo. Lo mismo si la confirmación tarda más que el timeout. Con `eventos_procesados` el segundo se descarta y el usuario recibe un solo mail.

El único caso que no cubre: si notificaciones manda el mail y la transacción falla justo después (al hacer commit), el evento se reintenta y el mail puede salir dos veces. El envío de un mail no es transaccional; es un caso muy raro y preferimos un mail repetido a uno perdido.

### Reintentos y DLQ del consumidor

El listener usa su propia fábrica (`outboxListenerFactory`); los listeners de logística siguen con la de siempre.

- **Errores que pueden arreglarse solos** (el destinatario todavía no llegó, la base no responde): se reintenta hasta 4 veces más esperando 1 s, 2 s, 4 s y 8 s.
- **Errores que no se arreglan reintentando** (tipo de evento desconocido, JSON roto, datos obligatorios en `null`, un mail con formato inválido): `EventoInvalidoException`, `BadRequestException` o `BusinessException`. Van directo a la DLQ, sin reintentos.
- Al agotar los reintentos el mensaje se rechaza sin reencolar y Rabbit lo manda a `notificaciones.outbox.dlq`. Se loguea con `ERROR`: `El evento <id> (<tipo>) de <origen> no se pudo procesar y queda en la dlq: <causa>`.

En la DLQ el mensaje conserva sus propiedades y el header `x-death` con la cola de origen y el motivo. Se puede ver desde la consola de Rabbit (*Queues → notificaciones.outbox.dlq → Get messages*).

## Logística: por qué no tiene outbox

Logística también publica eventos (inicio de ruta, entrega realizada, entrega no satisfactoria) y tiene la misma doble escritura: guarda en MongoDB y después publica en Rabbit. Si Rabbit está caído, el evento se loguea como error y se pierde.

Lo evaluamos y decidimos no hacerlo, por cómo está armado hoy:

- **MongoDB corre como instancia standalone**, y las transacciones de varios documentos de Mongo solo funcionan con *replica set*. Una colección `outbox` aparte no se podría escribir atómicamente con la entrega o la ruta: tendríamos de nuevo dos escrituras sueltas.
- La única forma atómica sería **guardar los eventos pendientes dentro del mismo documento** (por ejemplo, una lista `eventosPendientes` en la entrega), ya que en Mongo la escritura de un documento sí es atómica. El problema es que logística guarda reemplazando el documento entero (`datastore.save`) desde varios flujos (`RutaServiceImpl` guarda las entregas de la ruta, `EntregaServiceImpl` las vuelve a guardar al confirmarlas). Una copia vieja del documento guardada después borraría los eventos pendientes que había agregado otro flujo. Para hacerlo bien habría que agregar control de versión optimista (`@Version`) a esos documentos y revisar todos los flujos que los guardan.
- Además, esos mismos flujos ya hacen llamadas HTTP a donaciones que tampoco son transaccionales; el outbox solo resolvería una parte.

Si se quisiera hacer más adelante, el camino más simple es levantar Mongo como *replica set* de un solo nodo (`--replSet rs0` y `rs.initiate()`), escribir el evento en una colección `outbox` dentro de una transacción de Morphia (`datastore.withTransaction`) y reusar el mismo relay. Del lado de notificaciones no habría que cambiar nada.

## Configuración

| Servicio | Variable de entorno | Property | Default | Para qué |
|---|---|---|---|---|
| donaciones, incentivos | `OUTBOX_INTERVALO_MS` | `donatrack.outbox.intervalo-ms` | `2000` | cada cuánto corre el relay |
| donaciones, incentivos | `OUTBOX_TAMANO_LOTE` | `donatrack.outbox.tamano-lote` | `100` | eventos por vuelta |
| donaciones, incentivos | `OUTBOX_MAX_INTENTOS` | `donatrack.outbox.max-intentos` | `20` | intentos antes de quedar `FALLIDO` |
| donaciones | `SPRING_RABBITMQ_HOST` / `_PORT` / `_USERNAME` / `_PASSWORD` | `spring.rabbitmq.*` | `localhost` / `5672` / `guest` / `guest` | conexión a Rabbit (en el compose ya se pasaban) |

Sin variable (solo property): `donatrack.outbox.espera-base-ms` (2000), `espera-maxima-ms` (300000), `timeout-confirmacion-ms` (5000), `dias-retencion` (7), `relay-habilitado` (true; los tests de donaciones lo apagan). En notificaciones: `donatrack.events.queues.outbox`, `donatrack.events.routing-keys.outbox`, `donatrack.events.dead-letter.*` y `donatrack.events.reintentos.*` (ver `application.yaml`).

Donaciones tiene `management.health.rabbit.enabled=false`: con Rabbit caído el servicio sigue funcionando (los avisos esperan en el outbox), así que no tiene sentido que el health check lo marque `DOWN`.

## Cómo mostrarlo en la exposición

Con todo levantado (`docker compose up -d`). Para mirar el outbox:

```bash
docker compose exec mysql mysql -uroot -p"${DB_PASSWORD:-donatrack-local-db-password}" donaciones \
  -e "SELECT id, tipo, agregado, estado, intentos, proximo_intento, ultimo_error FROM outbox_eventos ORDER BY id DESC LIMIT 10;"
```

Las colas se ven en la consola de Rabbit, http://localhost:15672 (usuario y contraseña `guest` en local), o con:

```bash
docker compose exec rabbitmq rabbitmqctl list_queues name messages_ready consumers
```

### 1. Notificaciones caído: el aviso espera y llega cuando vuelve

1. `docker compose stop notificaciones-service`
2. Desde el panel del administrador, dar de alta un donante (o una entidad beneficiaria). El alta responde bien aunque notificaciones no esté.
3. En `outbox_eventos` aparecen las filas nuevas (`DESTINATARIO_REGISTRADO` y, si se pidió el mail de bienvenida, `NOTIFICACION_SOLICITADA`) ya en `ENVIADO`: Rabbit las confirmó. En la consola de Rabbit, `notificaciones.outbox.queue` tiene esos mensajes esperando y 0 consumidores.
4. `docker compose start notificaciones-service`. La cola se vacía, en los logs de notificaciones aparece `Procesando evento DESTINATARIO_REGISTRADO ...` y después el mensaje, y llega el mail. En `eventos_procesados` (base `notificaciones`) quedan sus ids.

Ojo: la cola la declara notificaciones al arrancar. Si nunca arrancó, Rabbit no tiene dónde dejar los mensajes, el relay los toma como no enviados (`ultimo_error`: `ninguna cola recibio el evento`) y quedan `PENDIENTE` hasta que notificaciones levante por primera vez.

### 2. Rabbit caído: los eventos esperan en la tabla y el outbox se vacía solo

1. `docker compose stop rabbitmq`
2. Dar de alta un donante. Responde bien.
3. Las filas quedan `PENDIENTE`, con `intentos` que van subiendo y `ultimo_error` con la causa. En los logs de donaciones: `Outbox: no se pudo publicar el evento ...`.
4. `docker compose start rabbitmq`. En el próximo reintento (como mucho lo que diga `proximo_intento`) las filas pasan a `ENVIADO` y notificaciones manda el mail.

### 3. Rollback: no sale ningún aviso

Es difícil de forzar desde la interfaz, pero se explica con el importador de CSV: los donantes, sus altas de destinatario y sus mails de credenciales se escriben en la misma transacción (`DonanteBatchProcessor.procesarBatch`). Si una fila hace fallar el lote, el rollback se lleva también los eventos y no sale ningún mail. Antes los avisos salían por HTTP fila por fila y no había forma de "deshacerlos".

### 4. Idempotencia: un evento repetido no manda dos mails

Volver a poner como pendiente un evento que ya salió:

```sql
UPDATE outbox_eventos SET estado = 'PENDIENTE' WHERE id = <id de una NOTIFICACION_SOLICITADA>;
```

El relay lo publica de nuevo con el mismo `evento_id` y notificaciones lo descarta: `El evento <id> (NOTIFICACION_SOLICITADA) de donaciones-service ya se habia procesado, se descarta el repetido`. No llega un segundo mail.

### 5. DLQ: lo que no se puede procesar no se pierde

Desde la consola de Rabbit, exchange `eventos` → *Publish message*, routing key `donaciones.notificacion`, propiedades `message_id=prueba-1` y `type=NOTIFICACION_SOLICITADA`, payload `{"destinatarioId": 999999, "mensaje": "hola"}`. Notificaciones lo reintenta 4 veces (se ve en el log, unos 15 segundos) y lo manda a `notificaciones.outbox.dlq`. Con `type=OTRA_COSA` va directo a la DLQ, sin reintentos.

## Tests

- `donaciones-service`: `OutboxRelayTest` (orden, corte del lote, el alta antes que sus mensajes, `FALLIDO`, espera exponencial), `NotificacionClientOutboxTest` (formato del payload, agregado, `MANDATORY`) y `EventosOutboxQueriesTest` (corre las `@Query` del repositorio contra H2 con el dialecto de MySQL; el lote sale como `... order by id limit ? for update of eo1_0 skip locked`).
- `notificaciones-service`: `EventoNotificacionServiceTest` (deduplicación, la marca antes del envío, eventos inválidos), `OutboxEventListenerTest` (qué se reintenta y qué no) y `OutboxListenerFactoryTest` (con la fábrica real: un error pasajero se reintenta y al agotarse se rechaza hacia la DLQ; uno inválido va directo).
- `incentivos-service`: `OutboxIncentivosTest`.
