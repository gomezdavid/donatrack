# GraphQL en DonaTrack (Entrega 6)

Sumamos GraphQL **solo para lectura** en dos servicios:

| Servicio | Endpoint | Qué se consulta |
|---|---|---|
| donaciones-service | `POST /graphql` | subdonaciones, donaciones, necesidades (con pedidos, bienes, historial de estados, donante, entidad, subcategoría) |
| logistica-service | `POST /graphql` | entregas y rutas (con camión, paradas y la entrega de cada parada) |

Todo lo que cambia datos (alta de donaciones, cambios de estado, planificar rutas, confirmar entregas) sigue por REST. GraphQL lo usamos donde el que consulta necesita decidir **qué campos** y **qué filtros**: listados del panel de administración, pantallas de seguimiento y reportes.

Los esquemas están en:

- `backend/donaciones-service/src/main/resources/graphql/schema.graphqls`
- `backend/logistica-service/src/main/resources/graphql/schema.graphqls`

## Autenticación

`/graphql` pide el mismo JWT que la API REST (`Authorization: Bearer <token>`), y pasa por el mismo filtro de seguridad. No hay usuario anónimo.

La consola **GraphiQL** (`/graphiql`) sirve para probar a mano y está **apagada por defecto**. Se prende levantando el servicio con `GRAPHIQL_ENABLED=true` (propiedad `spring.graphql.graphiql.enabled`). Con la consola prendida, la página en sí se deja abrir sin token (es HTML estático), pero cada consulta que hace a `/graphql` tiene que llevar el JWT en la solapa *Headers*:

```json
{ "Authorization": "Bearer eyJhbGciOi..." }
```

Si se entra por el gateway, la ruta de cada servicio tiene que dejar pasar `/graphql` (y `/graphiql` si se usa la consola).

## Esquema resumido

### donaciones-service

```graphql
type Query {
    subdonaciones(filtro: SubDonacionGraphQLFilter, pagina: Int = 0, tamano: Int = 10): SubDonacionPage!
    subdonacion(id: ID!): SubDonacion
    donaciones(filtro: DonacionGraphQLFilter, pagina: Int = 0, tamano: Int = 10): DonacionPage!
    donacion(id: ID!): Donacion
    necesidades(filtro: NecesidadGraphQLFilter, pagina: Int = 0, tamano: Int = 10): NecesidadPage!
    necesidad(id: ID!): Necesidad
}
```

- `SubDonacion`: datos propios (`estado`, `fechaAlta`, `cantidad`, `pesoKG`, `volumenM3`, ids) y, **solo si se piden**: `subCategoria { categoria }`, `donante`, `donanteNombre`, `beneficiarioNombre`, `vencimiento` (el más próximo entre sus bienes), `donacion`, `necesidad`, `bienes`, `estados` (historial).
- `Donacion`: `fecha`, `descripcion`, ids y, si se piden, `donante`, `representante`, `subDonaciones`.
- `Necesidad`: `descripcion`, `estado`, fechas, `recurrente` y, si se piden, `beneficiario` y `pedidos { subCategoria subDonaciones }`.
- Escalares propios: `Fecha` (`2026-12-09`) y `FechaHora` (`2026-12-09T10:30:00`).

### logistica-service

```graphql
type Query {
    entregas(filtro: EntregaGraphQLFilter, pagina: Int = 0, tamano: Int = 10): EntregaPage!
    entrega(id: ID!): Entrega
    rutas(filtro: RutaGraphQLFilter, pagina: Int = 0, tamano: Int = 10): RutaPage!
    ruta(id: ID!): Ruta
}
```

- `Entrega`: `deliveryCode`, `estado`, `direccion`, coordenadas, peso, volumen, cantidad, fechas, `donanteId`, `beneficiarioId` y, si se pide, `camion`. El id de la entrega es el mismo que el de la subdonación en donaciones-service.
- `Ruta`: `estado`, horarios estimados, distancia, duración y, si se piden, `camion` y `paradas { orden horarioEstimadoLlegada entrega }`.

## Filtros

Cada listado recibe un `input` de filtro. **Todos los campos son opcionales y se combinan con AND**; si no se manda filtro, trae todo lo que el usuario puede ver.

| Listado | Filtros |
|---|---|
| `subdonaciones` | `ids`, `donacionId`, `donanteId`, `beneficiarioId`, `necesidadId`, `categoriaId`, `subCategoriaId`, `estado`, `estados` (cualquiera de la lista), `fechaDesde`/`fechaHasta` (alta, inclusive), `texto` (nombre o razón social del donante, subcategoría y descripción de la donación) |
| `donaciones` | `ids`, `donanteId` (como donante o representante), `fechaDesde`/`fechaHasta`, `estadoSubDonacion` (donaciones con alguna subdonación en ese estado), `texto` |
| `necesidades` | `ids`, `beneficiarioId`, `estado`, `subCategoriaId` (con algún pedido de esa subcategoría), `recurrente`, `fechaDesde`/`fechaHasta`, `texto` |
| `entregas` | `ids`, `estado`, `estados`, `donanteId`, `beneficiarioId`, `camionId`, `fechaDesde`/`fechaHasta` (alta), `texto` (dirección o código de entrega) |
| `rutas` | `ids`, `estado`, `estados`, `camionId`, `entregaId` (rutas que pasan por esa entrega), `beneficiarioId` (rutas con alguna entrega de esa entidad), `fechaDesde`/`fechaHasta` (inicio estimado) |

Cómo se arman por dentro:

- **donaciones-service (MySQL/JPA)**: cada filtro presente agrega una condición a una `Specification` (reusamos las de la API REST y sumamos las de rango de fechas y texto). La búsqueda por texto escapa `%` y `_` para que el usuario no arme comodines.
- **logistica-service (MongoDB/Morphia)**: cada filtro agrega un `Filter` de Morphia a la query. Los rangos de fecha van en un `$and` para que el `$lte` no pise al `$gte`, y el texto se busca literal (sin interpretarlo como regex) y sin distinguir mayúsculas. Los filtros por camión y entrega comparan contra la referencia tal como la guarda Morphia.

### Paginación

`pagina` empieza en 0 y `tamano` va de 1 a 100 (fuera de rango devuelve un error `BAD_REQUEST`). Cada página trae `elementos`, `numeroPag`, `tamanoPag`, `totalPag` y `totalElementos`. **El count solo se hace si se pide `totalPag` o `totalElementos`**: una pantalla de "cargar más" no paga ese costo.

## Selección de campos y carga en lote

En la versión anterior el resolver devolvía el DTO de la API REST entero: aunque el cliente pidiera dos campos, el servicio cargaba todas las relaciones, y cada fila disparaba sus propios selects (N+1).

Ahora:

1. La consulta principal trae **solo las columnas propias** de la entidad (en donaciones, una proyección a un record con los ids de las relaciones; en logística, el documento sin los campos `@Reference`).
2. Cada campo que trae otra entidad se resuelve con `@BatchMapping`: Spring GraphQL junta todas las filas de la página y llama **una sola vez** al método, que busca todo con un `IN (...)`. Si el campo no está en la consulta, el método directamente no se ejecuta.

Lo medimos en los tests con las estadísticas de Hibernate:

| Consulta | Sentencias SQL |
|---|---|
| `subdonaciones { elementos { id estado } }` | 1 (la página) |
| `subdonaciones { totalElementos elementos { id donanteNombre subCategoria { descripcion categoria { descripcion } } bienes { descripcion estadoUso } } }` | 5 (página + count + donantes + subcategorías + bienes), sin importar cuántas filas tenga la página |

En logística pasa lo mismo: pedir el camión de 50 entregas son dos consultas (los ids de camión de esas entregas y los camiones con un `$in`), no 50.

## Quién ve qué

Usamos los mismos roles del JWT que en REST, y el alcance se aplica **antes** de consultar la base: el filtro que manda el usuario se acota a lo que puede ver. Si pide explícitamente algo ajeno, recibe un error `FORBIDDEN`. En los listados de logística esto es más estricto que el `GET /entregas` de REST, que hoy devuelve todas las entregas a cualquier usuario autenticado.

| Rol | donaciones-service | logistica-service |
|---|---|---|
| Administrador / servicio | todo | todo |
| Donante | sus subdonaciones y donaciones (como donante o representante). Necesidades: todas, pero dentro de cada pedido solo ve las subdonaciones propias | entregas de sus donaciones. Rutas no |
| Entidad beneficiaria | las subdonaciones asignadas a ella y sus propias necesidades. Donaciones no | sus entregas. Rutas no |
| Conductor | no consulta subdonaciones ni donaciones (necesidades sí, como cualquier usuario) | entregas y rutas de su camión (si no tiene camión asignado, listas vacías) |

Lo anidado respeta el mismo alcance: por ejemplo, un donante que mira `necesidad { pedidos { subDonaciones } }` solo ve sus subdonaciones dentro del pedido, no las que donaron otros.

## Errores

Los errores viajan en `errors` (con HTTP 200, como manda GraphQL), con el tipo en `extensions.classification`:

| Excepción | `classification` |
|---|---|
| sin permiso para lo pedido | `FORBIDDEN` |
| filtro o paginación inválidos, error de negocio | `BAD_REQUEST` |
| recurso inexistente | `NOT_FOUND` |
| cualquier otra | `INTERNAL_ERROR` (sin detalle interno) |

```json
{
  "errors": [{
    "message": "Solo podés consultar tus propias donaciones.",
    "path": ["subdonaciones"],
    "extensions": { "classification": "FORBIDDEN" }
  }],
  "data": null
}
```

## Ejemplos

### Subdonaciones en depósito de diciembre que vencen pronto (admin)

```graphql
query Deposito($filtro: SubDonacionGraphQLFilter, $pagina: Int) {
  subdonaciones(filtro: $filtro, pagina: $pagina, tamano: 20) {
    totalElementos
    elementos {
      id
      cantidad
      vencimiento
      donanteNombre
      subCategoria { descripcion unidad }
    }
  }
}
```

```json
{
  "filtro": { "estados": ["Deposito", "Vencido"], "fechaDesde": "2026-12-01", "fechaHasta": "2026-12-31" },
  "pagina": 0
}
```

Con `curl`:

```bash
curl -X POST http://localhost:8080/graphql \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"query":"query($f: SubDonacionGraphQLFilter){ subdonaciones(filtro:$f){ elementos { id estado } } }","variables":{"f":{"estado":"Deposito"}}}'
```

### Una necesidad con sus pedidos y lo que ya recibió (entidad beneficiaria)

```graphql
query Necesidad($id: ID!) {
  necesidad(id: $id) {
    descripcion
    estado
    pedidos {
      cantidadObjetivo
      cantidadActual
      cumplido
      subCategoria { descripcion }
      subDonaciones { estado donanteNombre }
    }
  }
}
```

```json
{ "id": 12 }
```

### Donaciones con alguna subdonación asignada (admin)

```graphql
query($desde: Fecha) {
  donaciones(filtro: { estadoSubDonacion: Asignado, fechaDesde: $desde }) {
    elementos {
      descripcion
      donante { nombre tipo }
      subDonaciones { estado }
    }
  }
}
```

### Entregas pendientes de un camión con texto (admin)

```graphql
query Entregas($filtro: EntregaGraphQLFilter) {
  entregas(filtro: $filtro) {
    totalPag
    elementos { id deliveryCode estado direccion camion { patente } }
  }
}
```

```json
{ "filtro": { "estados": ["PENDIENTE", "ASIGNADA"], "camionId": 3, "texto": "mozart" } }
```

### La ruta del chofer con sus paradas (conductor)

```graphql
query {
  rutas(filtro: { estado: EN_CURSO }) {
    elementos {
      horarioEstimadoInicio
      camion { patente }
      paradas {
        orden
        horarioEstimadoLlegada
        entrega { direccion estado }
      }
    }
  }
}
```

El conductor no necesita mandar `camionId`: el servicio lo completa con el camión que tiene asignado.

## Pantalla de consultas del cliente web

En el panel de administración agregamos **Consultas** (`/admin/consultas`). Lista subdonaciones (donaciones-service) o entregas (logistica-service) con filtros por estado, rango de fechas y texto, paginado, y con casillas para elegir las columnas.

- Las columnas tildadas son exactamente los campos que se piden: si no se tilda "Camión", logística ni consulta los camiones; si no se tilda "Bienes", donaciones no hace el select de bienes.
- La consulta se arma **solo con campos de un catálogo fijo**: lo que llega del formulario son claves, y una clave que no está en el catálogo se descarta. Lo que escribe el usuario (texto, fechas, estado) viaja en `variables`, nunca pegado en la consulta.
- Se pide `totalPag` porque la pantalla pagina, pero no `totalElementos`.
- Debajo de la tabla se puede ver la consulta GraphQL que se mandó.
- La llamada usa el mismo `ClientApiCaller` que el resto del panel (JWT de la sesión, con refresh si venció).

## Cómo lo probamos

| Test | Qué verifica |
|---|---|
| `donaciones-service/.../api/GraphQLDonacionesTests` | contra `/graphql` con el filtro de JWT real (H2): cantidad de selects según los campos pedidos, carga en lote, alcance por rol, paginación inválida |
| `logistica-service/.../api/LogisticaGraphQLTests` | slice `@GraphQlTest` con el repositorio mockeado: que sin pedir total ni camión no se consulten, que camiones y paradas se busquen una sola vez por página, alcance de conductor y donante |
| `logistica-service/.../mongo/MongoConsultasGraphQLRepositoryTest` | el filtro que arma Morphia (rango de fechas, referencias, texto sin distinguir mayúsculas), sin levantar Mongo |
| `webClient-service/.../controllers/ConsultasAdminControllerTest` | que la pantalla pida solo las columnas tildadas, que los filtros vayan en variables y que muestre los errores |

## gRPC o GraphQL

> ¿Priorizar eficiencia y tipado fuerte con gRPC es más adecuado que la flexibilidad en consultas que ofrece GraphQL, o depende estrictamente del contexto del sistema?

Depende del contexto, y en particular de **quién consume la API y para qué**. No resuelven el mismo problema:

- **gRPC** brilla en la comunicación **servicio a servicio**: contrato `.proto` compartido y versionado, serialización binaria (Protobuf) más chica y rápida que JSON, HTTP/2 con streaming en ambos sentidos y clientes generados con tipos en cada lenguaje. Las operaciones son fijas (cada RPC devuelve siempre el mismo mensaje): eso es una ventaja cuando las llamadas son conocidas y frecuentes. A cambio, un navegador no lo puede llamar directo (hace falta gRPC-Web y un proxy), es más difícil de inspeccionar a mano y cualquier necesidad nueva de datos implica cambiar el contrato y redeployar ambos lados.
- **GraphQL** brilla en el borde, entre **clientes y backend**: el cliente pide los campos que va a mostrar y trae entidades relacionadas en un solo viaje, sin que el backend tenga que crear un endpoint por pantalla. También es tipado (el esquema se valida en cada consulta y las herramientas lo introspeccionan), pero sobre JSON y HTTP común. Los costos son otros: hay que cuidar el N+1 en los resolvers, limitar lo que se puede pedir (tamaño de página, alcance por rol) y el cacheo HTTP es más difícil porque todo es `POST /graphql`.

Por eso no lo vemos como "eficiencia contra flexibilidad" en abstracto: gRPC es más eficiente **por llamada**, pero si el cliente tiene que hacer varias llamadas y descartar la mitad de los campos, la eficiencia total puede ser peor que una sola consulta GraphQL que trae justo lo necesario.

**Por qué elegimos GraphQL en DonaTrack:**

1. Lo que motivó la entrega son **consultas variables desde la interfaz**: el panel de administración, el seguimiento de donaciones del donante y las necesidades de la entidad muestran combinaciones distintas de subdonación + donante + subcategoría + bienes + estados. Con REST teníamos dos opciones malas: DTOs gigantes que cargaban todo (era lo que pasaba antes, con N+1 incluido) o un endpoint por pantalla. GraphQL nos dio una sola API de lectura por servicio con filtros combinables.
2. El consumidor es nuestro **cliente web SSR**, que ya habla HTTP + JSON con JWT. GraphQL entró sin infraestructura nueva: mismo puerto, mismo filtro de seguridad, misma forma de llamar desde `ClientApiCaller`. gRPC nos obligaba a sumar HTTP/2 extremo a extremo, generación de código desde `.proto` en cada servicio y un proxy para cualquier cosa que venga de un navegador.
3. La comunicación **entre servicios** de DonaTrack es poca y de baja frecuencia (asignar una donación, crear una entrega, avisar un cambio de estado). Ahí el ahorro de serializar en binario no cambia nada perceptible, y ya tenemos REST funcionando. Si en el futuro apareciera un flujo interno de alto volumen (por ejemplo, ubicaciones de camiones en tiempo real entre logística y otro servicio), ese sería el lugar natural para evaluar gRPC con streaming, **sin cambiar** la API GraphQL que usan los clientes.
4. Los riesgos típicos de GraphQL los atacamos explícitamente: carga en lote con `@BatchMapping` (sin N+1), count solo si se pide, tamaño de página acotado a 100, alcance por rol aplicado antes de consultar y errores tipados.

**Pendiente**: el esquema de donaciones tiene ciclos (`SubDonacion.donacion.subDonaciones...`). Hoy lo acota el tamaño de página y la carga en lote (cada nivel es una sola consulta), pero conviene sumar un límite de profundidad de consulta antes de exponer `/graphql` fuera de la red interna.
