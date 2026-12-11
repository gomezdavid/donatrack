# Cambios funcionales

Resumen de los ajustes que hicimos para cumplir lo que pide la consigna en donaciones, matchmaking,
estados de la donación, insignias y ranking. Para cada punto: qué pide la consigna, qué cambiamos y
cómo se prueba.

## 1. Endpoint de saludo de Donaciones

**Consigna (entrega 1):** un GET en el servicio de Donaciones que devuelva
`Hola desde el servicio de Donaciones.`

**Qué cambiamos:** el endpoint se había perdido en un refactor. Lo volvimos a sumar en
`HolaController`, en `GET /` y `GET /hola`, sin token.

**Cómo se prueba:** `GET http://<donaciones>/hola` sin header `Authorization` devuelve `200` con el texto exacto.

## 2. Pesos del matchmaking configurables por el administrador

**Consigna (entrega 2):**

- Compatibilidad semántica: `S = a1·χ1² + a2·χ2 + a3·χ3` (la similitud textual va al cuadrado, como en el polinomio de la consigna), con `a1 + a2 + a3 = 1`, configurables por el administrador (ejemplo 0.4 / 0.4 / 0.2).
- Prioridad a sub-atendidos: `S = 1 / (1 + α·CantDonacionesTrimestre)`, con α de ejemplo 0.1.

**Antes:** los pesos estaban fijos en el código en 0.6 / 0.4 / 0.2, que suman 1.2, así que el puntaje
se podía pasar de 1. α también era fijo, en 0.5.

**Qué cambiamos:**

- Nueva tabla `parametros_matchmaking` (entidad `ParametrosMatchmaking`) con a1, a2, a3 y α. Guarda también quién los cambió y cuándo. Si no hay ninguna fila se usan los valores de la consigna: 0.4 / 0.4 / 0.2 y α = 0.1.
- La validación vive en el dominio. Cada peso tiene que estar entre 0 y 1, los tres tienen que sumar 1 (con una tolerancia de 0.001 por el redondeo del formulario) y α tiene que ser mayor a 0 y como máximo 1. Se rechazan los nulos y los NaN. Si algo no cumple, se responde `400` con el motivo y no se toca nada.
- `GET /asignaciones/parametros` y `PUT /asignaciones/parametros` en Donaciones, solo para administradores.
- Los dos algoritmos reciben los parámetros. Cada corrida del matchmaking los lee una sola vez, así toda la corrida usa los mismos valores.
- En el panel de administración sumamos la sección **Parámetros de asignación** (`/admin/matchmaking`):
  - muestra la suma de los pesos mientras se escribe;
  - tiene un botón para volver a los valores de la consigna;
  - si Donaciones rechaza los valores, muestra el motivo.

**Cómo se prueba:**

- `PUT` con 0.6 / 0.4 / 0.2 → `400` ("tienen que sumar 1 y suman 1.200").
- `PUT` con 0.5 / 0.3 / 0.2 y α 0.2 → `200`. El `GET` siguiente devuelve esos valores y `porDefecto: false`.
- Un usuario no admin recibe `403`.

## 3. Diagrama de estados de la donación

**Consigna (entrega 2):**

- Camino normal: En depósito → Asignación realizada → Lista para entregar → En traslado → Entregada.
- Entrega fallida: vuelve al depósito, con justificación.
- Vencida: la marca el administrador.

**Antes:** se podía pasar de cualquier estado a cualquier otro. Además, el historial se guardaba
aunque el cambio se rechazara.

**Qué cambiamos:** cada estado sabe a cuáles puede pasar (`EstadoDonacion.siguientes()`):

| Desde | Puede pasar a |
|---|---|
| Deposito | Asignado, Vencido |
| Asignado | ListoEntrega, Deposito (se quita del pedido), Vencido |
| ListoEntrega | EnTraslado |
| EnTraslado | Entregado, EntregaFallida |
| EntregaFallida | Asignado (se replanifica), Deposito, Vencido |
| Entregado, Vencido | ninguno (son finales) |

- `SubDonacion.cambiarEstado` valida la transición:
  - Si no es válida, tira un error de negocio (`400`) que explica desde dónde a dónde se puede pasar.
  - Solo se escribe el historial si el cambio se aplicó.
  - Para pasar a Asignado, la subdonación tiene que estar en un pedido.
- Pedir el mismo estado en que ya está la subdonación no es un error: devuelve el último registro sin duplicar el historial. Esto cubre los reintentos de Logística.
- Si vuelve al depósito o se vence, se libera del pedido.
- `GET /donaciones/estados/transiciones` devuelve el diagrama, para que los clientes sepan qué ofrecer.
- Revisamos quién cambia estados:
  - Logística: al finalizar una ruta, las entregas que seguían en traslado pasan primero a EntregaFallida (y se avisa la entrega no satisfactoria) y después vuelven a Asignado para replanificar, porque de EnTraslado no se puede volver directo a Asignado.
  - Panel de depósitos: solo se puede marcar como vencida una donación que está en depósito.

**Cómo se prueba:**

- Una subdonación recién creada está en Deposito y su historial tiene un solo registro.
- `POST /donaciones/subdonaciones/{id}/estado` con `EnTraslado` → `400`, sin registro nuevo en el historial.
- El camino completo de asignación, ruta, inicio de recorrido y confirmación termina en Entregado.

## 4. Insignias visibles y categoría pública

**Consigna (incentivos):**

- La categoría (Colaborador / Sostenedor / Transformador) es visible públicamente junto al nombre.
- Cada misión da una insignia, que se ve en el perfil si el donante la configura como visible.

**Qué cambiamos:**

- La insignia guarda la categoría de la misión que la otorgó.
- Las insignias nuevas arrancan ocultas: mostrarlas es decisión del donante.
- `PUT /incentivos-service/incentivos/{id}/insignias/{insigniaId}/visibilidad` con `{"visible": true|false}`, solo para el propio donante o un admin. Si la insignia no es del donante, responde `404`.
- `GET /incentivos-service/publico/donantes/{id}` devuelve el perfil público:
  - el nombre, con la inicial del apellido;
  - la categoría;
  - solo las insignias visibles.
- `GET /incentivos-service/publico/destacados` devuelve el top 3 del último ranking guardado, con la categoría y las insignias visibles de cada uno.
- En la página web:
  - En **Incentivos**, cada insignia muestra su categoría y un botón para mostrarla u ocultarla en el perfil público, que está enlazado desde ahí.
  - Página pública `/donantes/{id}` con el nombre, la categoría al lado y las insignias visibles.
  - En el inicio, la sección **Donantes destacados del mes**, con el top 3 del último ranking: puesto, nombre (con link al perfil), categoría e insignias visibles.

**Cómo se prueba:**

1. Un donante completa una misión. La insignia aparece oculta en Incentivos y no figura en `/donantes/{id}`.
2. La marca como visible y ya aparece en el perfil público.
3. Con un ranking guardado, el inicio muestra el top 3 con la categoría al lado del nombre.

## 5. Ranking mensual sobre el mes cerrado

**Consigna:** al cierre de cada mes se arma el ranking por misiones cumplidas en ese período, se
guarda y se destaca el top 3.

**Antes:** el workflow de n8n (`n8n/donatrack-insignias-y-ranking.json`) tenía
`MES_ACTUAL = true`. Como el cron corre el día 1, armaba el ranking del mes que recién empezaba,
que sale prácticamente vacío.

**Qué cambiamos:**

- n8n:
  - "Definir periodo" toma el mes anterior (`MES_ACTUAL = false`). Lo calcula con la zona horaria de n8n y, si no está disponible, con `Date`.
  - El disparador queda explícito: día 1 a las 00:05.
- Incentivos: `/ranking/actual` y la lista de períodos arrancan por el último mes cerrado.
- Panel de métricas: el mes por defecto es el más reciente que tiene ranking.

**Cómo se prueba:**

- Ejecutar el workflow a mano: el período que manda a `POST /incentivos-service/ranking/{periodo}` es el mes anterior.
- `GET /incentivos-service/ranking/actual` devuelve ese período.

## 6. Tests

- `EstadoDonacionTest` compara cada par de estados contra el diagrama y cubre:
  - los estados finales;
  - el camino normal y el de entrega fallida;
  - que un cambio rechazado no mueva el estado ni deje historial;
  - que para asignar haga falta un pedido.
- `ParametrosMatchmakingTest` cubre:
  - los valores por defecto;
  - el rechazo de 0.6 / 0.4 / 0.2;
  - los rangos, nulos y NaN;
  - las fórmulas;
  - que los dos algoritmos usen los pesos y el α configurados.

## Entidades, mapa y seguimiento

### 1. Entrega "No recibida"

**Qué pide la consigna:** si la entidad informa que no recibió la entrega en el día, queda como "No recibida", el caso lo revisan las personas administradoras y, si la donación vuelve al depósito, la entrega vuelve a "Pendiente". En donaciones la "Entrega fallida" tiene que guardar una justificación.

**Qué cambiamos:**

- En el panel de la entidad, `/beneficiario/confirmar` tiene dos opciones: "La recibí" y "No la recibí". La segunda pide un motivo (lista cerrada más "Otro motivo", con detalle obligatorio en ese caso) y se puede abrir directo con `?codigo={id}&opcion=no-recibida`. Desde el inicio y desde "Donaciones asignadas" (las que están en traslado) hay links a las dos opciones.
- El formulario manda `POST /beneficiario/confirmar/no-recibida` (`codigoDonacion`, `motivo`, `detalle`) y el cliente web llama a logística `POST /entregas/{id}/confirmar` con estado `NO_RECIBIDA` y el motivo como razón.
- Logística guarda el motivo en la entrega (`motivoNoRecibida`), lo manda a donaciones como justificación del estado "Entrega fallida" (antes iba un texto fijo) y publica `EntregaNoSatisfactoria`, que ya avisaba a la entidad, al donante y a los administradores.
- Logística controla que la entrega sea de la entidad que responde (si no, 403) y que esté en traslado.
- La vuelta a "Pendiente" ya estaba: cuando la ruta termina, las entregas que no se entregaron vuelven al depósito.
- Los administradores ven las entregas no recibidas, con el motivo que escribió la entidad, en `/admin/seguimiento`.

### 2. Varias fotos al confirmar la recepción

**Qué pide la consigna:** la entidad confirma la recepción "cargando fotos" (requerimiento 12).

**Qué cambiamos:**

- El formulario de confirmación acepta hasta 5 fotos (JPG, PNG o WEBP, de hasta 10 MB cada una), con vista previa. Se validan antes de confirmar, así una foto inválida no deja la entrega confirmada sin fotos.
- Cada foto se sube a media-service desde donaciones y queda registrada en la tabla nueva `foto_entrega`, asociada al cambio de estado "Entregado" (máximo 10 por entrega). La primera sigue siendo la portada, así que la galería y las imágenes que ya existían no cambian.
- Donaciones expone `GET /imagenes/subdonaciones/{id}/fotos` (lista) y `GET /imagenes/subdonaciones/{id}/fotos/{indice}` (cada imagen).
- En el cliente web hay un visor ("Ver fotos") en la galería pública, en las donaciones entregadas del panel de la entidad y del donante, y en los popups del mapa público. Usa `GET /galeria/imagen/{id}/fotos` (devuelve la cantidad) y `GET /galeria/imagen/{id}/fotos/{indice}`.
- Si alguna foto no se puede subir, la entrega queda confirmada igual y le avisamos a la entidad cuántas fallaron.

### 3. Mapas

**Qué pide la consigna:** mostrar las donaciones ya entregadas en un mapa interactivo y ver sus detalles al hacer clic en cada marcador (requerimiento 2). En el seguimiento, mostrar los camiones con su ubicación y la última actualización (requerimientos 9 y 14).

**Qué cambiamos:**

- **Mapa público (`/mapa`):**
  - Antes cortaba en 50 entidades y 150 entregas. Ahora recorre todas las páginas de donaciones entregadas y muestra solo las entidades que recibieron algo.
  - Cada marcador abre un popup al hacer clic (antes era un tooltip al pasar el mouse). El popup muestra el nombre, la dirección y la lista de entregas (fecha, producto y cantidad), cada una con su botón "Ver fotos".
  - Cuando hay muchos marcadores se agrupan (Leaflet.markercluster).
- **Mapa de seguimiento de la entidad y del donante (inicio del panel):**
  - Recorre todas las páginas de entregas en traslado y de posiciones.
  - Cada camión muestra la velocidad y la última actualización, en el popup y en una lista debajo del mapa.
  - El refresco cada 5 segundos ahora actualiza la hora. Antes leía `timeStamp` y el JSON trae `timestamp`, así que nunca cambiaba.
  - Un camión que todavía no informó su posición aparece en la lista y se ubica en el mapa cuando llega el primer reporte.
- **Mail de inicio de ruta:** el link ahora va a `/acceso/seguimiento`. Esa dirección manda a cada uno a su mapa (entidad o donante al inicio del panel, administrador al dashboard) y, si no hay sesión, al login.

### 4. Dashboard de seguimiento de camiones (administración)

**Qué pide la consigna (entrega 3):** mostrar en un dashboard administrativo la posición actual de los camiones y su avance sobre la ruta asignada en tiempo real.

**Qué cambiamos:**

- Logística expone `GET /camiones/seguimiento` (solo admin, paginado). Para cada camión activo devuelve:
  - su última posición y velocidad;
  - la ruta en curso, o si no tiene, la próxima planificada;
  - el estado de la ruta, las paradas visitadas sobre el total, la próxima parada y la lista de paradas en orden.
- En el cliente web, `/admin/seguimiento` (link "Seguimiento de camiones" en el menú del administrador) muestra:
  - un mapa con cada camión, su ruta y las paradas coloreadas por estado (por visitar, entregada, no recibida);
  - una tabla con patente, estado, velocidad, última actualización, ruta y avance con barra de progreso.
- El mapa y la tabla se refrescan cada 10 segundos con `GET /admin/seguimiento/camiones`, sin recargar la página.
- Debajo está la lista de entregas no recibidas para revisar (punto 1).
- Corregimos el listado de "últimas posiciones" de logística (`GET /logistica-service/ubicacion`). Traía todo el historial a memoria y podía devolver una posición vieja. Ahora usa la misma consulta que `/{camionId}`: ordena por fecha y, si dos reportes tienen la misma fecha, se queda con el último guardado. También validamos las coordenadas que manda el GPS.

### 5. Pruebas

- Logística:
  - `UbicacionServiceTest`: última posición por camión, desempate y paginado.
  - `ConfirmarEntregaServiceTest`: motivo, dueño de la entrega y estados válidos.
  - `SeguimientoServiceTest`: ruta en curso o próxima y avance.
  - `EntregaTest`.
- Donaciones:
  - `FotosEntregaTest`: varias fotos, portada, tope y entregas viejas con una sola foto.
- Cliente web:
  - `BeneficiarioServiceTest`
  - `EntregasBeneficiarioTest`
  - `MapaPublicoTest`
  - `SeguimientoControllerTest`
  - `SeguimientoMapperTest`
  - `PaginasTest`
