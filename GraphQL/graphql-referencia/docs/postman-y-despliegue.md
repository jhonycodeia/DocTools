# Despliegue y peticiones GraphQL con Postman

Esta guía indica cómo levantar Catálogo, Pedidos y Apollo Router, cómo autenticar las peticiones y cómo ejecutar cada operación del repositorio desde Postman.

## Qué recibe el puerto 4000 y cómo se enruta

| Destino | Puerto | Uso |
| --- | ---: | --- |
| Apollo Router | `4000` | Endpoint recomendado para consultas y mutaciones. Recibe la operación pública, consulta el supergraph y llama a uno o a ambos subgrafos según los campos seleccionados. |
| Subgrafo Catálogo | `8081` | Para probar Catálogo de forma aislada. No puede resolver campos que pertenezcan exclusivamente a Pedidos. |
| Subgrafo Pedidos | `8082` | Para probar Pedidos de forma aislada y para las suscripciones WebSocket locales. |

Una petición federada como `PedidoFederado` puede solicitar `order` a Pedidos y datos de producto a Catálogo. El cliente manda **una** operación a `http://127.0.0.1:4000/graphql`; Apollo Router prepara un plan, ejecuta los `Fetch` necesarios y combina la respuesta. No hay una URL REST por ejercicio: las consultas y mutaciones HTTP comparten `/graphql`, y la operación GraphQL indica qué campos se solicitan. `TarifaPorPeso` y `PedidoFederado` deben probarse contra el router para observar la resolución entre subgrafos.

Las suscripciones de esta configuración local se conectan directamente por WebSocket a `ws://127.0.0.1:8082/graphql`. El passthrough WebSocket del router requiere la configuración GraphOS indicada por separado en `contratos/federacion/suscripciones.graphos.yaml`.

## Autenticación en Postman

No existe un endpoint `/login` ni se emite un token JWT. Cada servicio autentica con **HTTP Basic** en cada petición. Apollo Router reenvía el encabezado `Authorization` al subgrafo correspondiente.

1. En Postman crea una petición HTTP `POST` a la URL elegida.
2. Abre **Authorization**, selecciona **Basic Auth** e introduce uno de estos usuarios:

   | Usuario | Contraseña | Uso |
   | --- | --- | --- |
   | `cliente` | `cliente-local` | Consultas normales, pedidos propios, checkout y suscripciones propias. |
   | `admin` | `admin-local` | Operaciones administrativas, escrituras de Catálogo, cambios de estado e informes de ventas. |

3. En **Headers**, confirma `Content-Type: application/json` y `Accept: application/json`.
4. En **Body**, selecciona **GraphQL**. Pega el documento en **GraphQL Query** y los valores en **GraphQL Variables** como JSON. Cada ejemplo de abajo contiene una sola operación con nombre, por lo que no tienes que configurar `operationName` aparte.

El transporte HTTP equivalente tiene la forma siguiente. El modo **GraphQL** de Postman genera este mismo tipo de cuerpo:

```json
{
  "operationName": "PedidosFiltrados",
  "query": "query PedidosFiltrados($filtro: OrderFilter, $limite: Int = 10) { orders(filter: $filtro, limit: $limite) { id status version createdAt totalCents } }",
  "variables": {
    "filtro": { "status": "PLACED", "sort": "NEWEST" },
    "limite": 10
  }
}
```

Una respuesta GraphQL puede contener `data`, `errors`, o ambos. Errores de autenticación del transporte suelen responder HTTP `401`; un usuario autenticado sin permiso recibe un error GraphQL de autorización.

## Despliegue local completo con Docker Compose

Este camino levanta los dos subgrafos y Apollo Router. H2 se crea en memoria al iniciar cada servicio. Redis y Kafka no son necesarios para los ejemplos básicos y no forman parte del Compose predeterminado.

Abre PowerShell en la raíz del repositorio y entra a la aplicación:

```powershell
cd .\graphql-referencia
java -version
node --version
npm --version
docker compose version
```

Usa JDK 25, Node.js 24 o posterior, npm y Docker con Compose. Compila y ejecuta las pruebas Java; después instala las herramientas locales, compone el supergraph y verifica los contratos GraphQL:

```powershell
.\mvnw.cmd -B -ntp clean verify
npm --prefix herramientas ci
npm --prefix herramientas run verificar
```

`npm run verificar` genera `target/federacion/supergraph.graphql`, el archivo que monta el router. Levanta el entorno completo:

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f router
```

Cuando los tres contenedores estén en ejecución, Postman puede usar:

- `http://127.0.0.1:4000/graphql` para consultas y mutaciones (incluidas las federadas).
- `http://127.0.0.1:8081/graphql` para probar Catálogo aislado.
- `http://127.0.0.1:8082/graphql` para probar Pedidos aislado.
- `ws://127.0.0.1:8082/graphql` para suscripciones.

Para detener el entorno:

```powershell
docker compose down
```

H2 es efímera: al detener y volver a levantar los servicios, se pierden los cambios y vuelven a insertarse las semillas. Si cambias código Java, vuelve a ejecutar `mvnw clean verify` antes de `docker compose up --build`. Si cambias SDL o configuración de composición, vuelve a ejecutar `npm --prefix herramientas run verificar` antes de reiniciar Compose.

## Despliegue por procesos locales

Este modo sirve para depurar un servicio o probarlo directamente. Desde `graphql-referencia/`, compila y genera primero el supergraph:

```powershell
.\mvnw.cmd -B -ntp clean verify
npm --prefix herramientas ci
npm --prefix herramientas run verificar
```

Inicia cada comando en una terminal distinta, manteniendo las terminales abiertas:

```powershell
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar
```

```powershell
java -jar servicios/pedidos/target/pedidos-1.0.0-SNAPSHOT.jar
```

En una tercera terminal, con Apollo Router instalado y disponible en `PATH`, inicia el gateway:

```powershell
router --dev --config contratos/federacion/router.yaml --supergraph target/federacion/supergraph.graphql
```

El modo `--dev` deja inspeccionar los planes de consulta. Sin router, las peticiones directas siguen disponibles en `8081` y `8082`, pero no puedes ejecutar una consulta que requiera combinar campos de ambos subgrafos.

Redis y Kafka son perfiles opcionales. Para habilitarlos, primero deben estar ejecutándose localmente; consulta [datos y eventos](datos-y-eventos.md) para los perfiles, puertos y variables de entorno.

Con Redis y Kafka escuchando en los puertos predeterminados (`6379` y `9092`), detén las instancias sin perfiles y vuelve a arrancarlas así para habilitar Redis en ambos servicios y Kafka en Pedidos:

```powershell
java -jar servicios/catalogo/target/catalogo-1.0.0-SNAPSHOT.jar --spring.profiles.active=redis
```

```powershell
java -jar servicios/pedidos/target/pedidos-1.0.0-SNAPSHOT.jar --spring.profiles.active=redis,kafka
```

## Consultas de Catálogo

Las consultas de esta sección funcionan a través del router `http://127.0.0.1:4000/graphql` o directamente en Catálogo `http://127.0.0.1:8081/graphql`. Usa `cliente` salvo que se indique `admin`.

### `TiposDeDatos` — escalares, enums, listas y nulabilidad

**Tipo:** Query. **Autenticación:** cliente. **Destino recomendado:** `POST http://127.0.0.1:4000/graphql`.

**GraphQL Query:**

```graphql
query TiposDeDatos($input: ScalarInput! = {}) {
  echoScalars(input: $input) {
    id text count rating active status optionalText
    date timestamp exactAmount largeCount traceId website metadata
    optionalList requiredList optionalListOfRequiredItems requiredListOfRequiredItems matrix
  }
}
```

**GraphQL Variables:** el documento [escalares.json](../contratos/operaciones/variables/escalares.json) contiene este caso completo. También puedes probar los valores predeterminados enviando `{}`.

```json
{
  "input": {
    "id": 1001,
    "text": "Teclado",
    "count": 24,
    "rating": 4.75,
    "active": true,
    "optionalText": null,
    "date": "2026-12-13",
    "timestamp": "2026-12-13T09:30:00-05:00",
    "exactAmount": "129900.45",
    "largeCount": 4500000000,
    "traceId": "c5e25ca9-1e42-46e8-8ae3-4eafcfaae46b",
    "website": "https://example.com/catalogo",
    "metadata": { "etiquetas": ["oferta", "local"], "promocion": true },
    "status": "ACTIVE",
    "optionalList": ["negro", null],
    "requiredList": [null, "blanco"],
    "optionalListOfRequiredItems": [],
    "matrix": [[1, 2], [3]]
  }
}
```

### `CatalogoProfundo` — alias, fragmentos, relaciones recursivas y directivas

**Tipo:** Query. **Autenticación:** cliente. **Destino:** `POST http://127.0.0.1:4000/graphql` o Catálogo `8081`.

```graphql
query CatalogoProfundo($id: ID! = "p-keyboard", $incluirRelacionados: Boolean! = true) {
  principal: product(by: { id: $id }) {
    ...VistaProducto
    related @include(if: $incluirRelacionados) {
      ...VistaProducto
      category {
        name
        parent { name children { name products { id name brand { name } } } }
      }
    }
  }
  alternativa: product(by: { id: "p-mouse" }) { ...VistaProducto }
  nodo: catalogNode(id: $id) { __typename id name ... on Product { sku } }
}

fragment VistaProducto on Product {
  id sku name marketingTitle description inStock status version
  price { amount currency }
  brand { id name website }
}
```

**GraphQL Variables:**

```json
{
  "id": "p-keyboard",
  "incluirRelacionados": true
}
```

### `CategoriaPorId` — navegación desde una categoría concreta

**Tipo:** Query. **Autenticación:** cliente. **Destino:** router `4000` o Catálogo `8081`.

```graphql
query CategoriaPorId($id: ID!) {
  category(id: $id) {
    id name description
    parent { id name parent { id name } }
    children { id name products { id sku name } }
    products { id sku name brand { name } }
  }
}
```

**GraphQL Variables:**

```json
{
  "id": "c-mechanical"
}
```

### `ProductoLegacy` — campo obsoleto y evolución compatible

**Tipo:** Query. **Autenticación:** cliente. **Destino:** router `4000` o Catálogo `8081`.

```graphql
query ProductoLegacy($id: ID!) {
  legacyProduct(id: $id) { id name status }
}
```

**GraphQL Variables:** el campo está marcado `@deprecated`; úsalo para estudiar compatibilidad y reemplázalo por `product(by: { id: $id })` en código nuevo.

```json
{
  "id": "p-keyboard"
}
```

### `PaginaDeProductos` — filtros, orden y paginación por cursor

**Tipo:** Query. **Autenticación:** cliente. **Destino:** router `4000` o Catálogo `8081`.

```graphql
query PaginaDeProductos($filtro: ProductFilter, $cursor: String, $orden: ProductOrder! = PRICE_ASC) {
  products(filter: $filtro, order: $orden, page: { first: 2, after: $cursor }) {
    totalCount
    edges { cursor node { id sku name price { amount currency } } }
    pageInfo { startCursor endCursor hasNextPage hasPreviousPage }
  }
}
```

**GraphQL Variables:** copia `pageInfo.endCursor` de una respuesta y úsalo como `cursor` en la siguiente página. Para iniciar:

```json
{
  "filtro": { "categoryId": "c-peripherals", "statuses": ["ACTIVE"], "inStock": true },
  "cursor": null,
  "orden": "PRICE_ASC"
}
```

### `BuscarEnCatalogo` — unión, interfaz y fragmentos por tipo

**Tipo:** Query. **Autenticación:** cliente. **Destino:** router `4000` o Catálogo `8081`.

```graphql
query BuscarEnCatalogo($texto: String! = "a", $ocultarMarca: Boolean! = false) {
  searchCatalog(text: $texto) {
    __typename
    ... on Product { id sku name }
    ... on Category { id name parent { id } }
    ... on Brand @skip(if: $ocultarMarca) { id name website }
  }
  categories { id name children { id name } }
}
```

**GraphQL Variables:**

```json
{
  "texto": "escritorio",
  "ocultarMarca": false
}
```

### `InformeDeInventario` — JOIN, agregación y ranking SQL

**Tipo:** Query. **Autenticación:** cliente. **Destino:** router `4000` o Catálogo `8081`.

```graphql
query InformeDeInventario($filtro: ReportFilter) {
  catalogReport(filter: $filtro) {
    currency totalStockValue
    categories { categoryId categoryName productCount units stockValue averagePrice }
    inventoryRanking { sku rankInCategory unitPrice units aboveCategoryAverage }
  }
}
```

**GraphQL Variables:**

```json
{
  "filtro": { "currency": "COP", "minimumProducts": 1, "activeOnly": true }
}
```

## Mutaciones de Catálogo

Todas las mutaciones de Catálogo requieren `admin:admin-local`. Ejecútalas en el router `4000` o directamente en `8081`. Los cambios se guardan en H2 y desaparecen al reiniciar el servicio.

### `CrearProducto` — input compuesto y validado

**Tipo:** Mutation. **Autenticación:** admin. **Destino:** router `4000` o Catálogo `8081`.

```graphql
mutation CrearProducto($input: CreateProductInput!) {
  createProduct(input: $input) {
    product { id name version category { name parent { id name } } }
    problems { code message currentVersion }
  }
}
```

**GraphQL Variables:** el `sku` debe ser único. El [archivo de variables de alta](../contratos/operaciones/variables/crear-producto.json) contiene otro ejemplo.

```json
{
  "input": {
    "sku": "REF-POSTMAN-01",
    "name": "Soporte ajustable",
    "description": "Alta de ejemplo desde Postman.",
    "categoryId": "c-peripherals",
    "brandId": "b-andes",
    "price": { "amount": "45000.00", "currency": "COP" },
    "inventory": { "warehouseCode": "BOG-01", "units": 12, "weightGrams": 500 },
    "status": "ACTIVE"
  }
}
```

### `EditarProducto` — parche con diferencia entre omitido y `null`

**Tipo:** Mutation. **Autenticación:** admin. **Destino:** router `4000` o Catálogo `8081`.

```graphql
mutation EditarProducto($id: ID!, $version: Long!, $parche: ProductPatch!) {
  patchProduct(id: $id, expectedVersion: $version, patch: $parche) {
    product { id name description version price { amount currency } }
    problems { code message currentVersion }
  }
}
```

**GraphQL Variables:** con `description: null` se borra la descripción; si no incluyes `description`, se conserva. El producto semilla empieza con versión `0`; consulta su versión actual antes de editarlo.

```json
{
  "id": "p-keyboard",
  "version": 0,
  "parche": { "description": null }
}
```

### `AjustarInventario` — unión tipada y control optimista de versión

**Tipo:** Mutation. **Autenticación:** admin. **Destino:** router `4000` o Catálogo `8081`.

```graphql
mutation AjustarInventario($input: AdjustStockInput!) {
  adjustStock(input: $input) {
    __typename
    ... on StockAdjusted { previousStock currentStock product { id version } }
    ... on CatalogProblem { code message currentVersion }
  }
}
```

**GraphQL Variables:** `expectedVersion` debe coincidir con la versión actual del producto.

```json
{
  "input": { "productId": "p-keyboard", "expectedVersion": 0, "delta": 1 }
}
```

### `ImportarProductos` — lote atómico de hasta diez productos

**Tipo:** Mutation. **Autenticación:** admin. **Destino:** router `4000` o Catálogo `8081`.

```graphql
mutation ImportarProductos($input: ImportProductsInput!) {
  importProducts(input: $input) {
    products { id sku stock category { id name } }
    problems { code message }
  }
}
```

**GraphQL Variables:** se revierte el lote entero si algún alta no es válida. Usa un SKU que no exista todavía.

```json
{
  "input": {
    "products": [
      {
        "sku": "REF-POSTMAN-02",
        "name": "Base para monitor",
        "description": "Importación de ejemplo.",
        "categoryId": "c-peripherals",
        "price": { "amount": "35000.00", "currency": "COP" },
        "inventory": { "warehouseCode": "BOG-01", "units": 8, "weightGrams": 700 },
        "status": "ACTIVE"
      }
    ]
  }
}
```

### `DosAjustesEnSerie` — alias y ejecución serial de campos de mutación

**Tipo:** Mutation. **Autenticación:** admin. **Destino:** router `4000` o Catálogo `8081`.

```graphql
mutation DosAjustesEnSerie($primero: AdjustStockInput!, $segundo: AdjustStockInput!) {
  primero: adjustStock(input: $primero) { ...ResultadoAjuste }
  segundo: adjustStock(input: $segundo) { ...ResultadoAjuste }
}

fragment ResultadoAjuste on StockResult {
  __typename
  ... on StockAdjusted { currentStock product { id version } }
  ... on CatalogProblem { code currentVersion }
}
```

**GraphQL Variables:** los campos raíz de una mutación se ejecutan en serie. La segunda operación espera la versión incrementada por la primera.

```json
{
  "primero": { "productId": "p-keyboard", "expectedVersion": 0, "delta": 1 },
  "segundo": { "productId": "p-keyboard", "expectedVersion": 1, "delta": -1 }
}
```

## Consultas de Pedidos y Federación

Estas consultas funcionan en el router `4000` o en Pedidos `8082`, salvo que se indique que dependen de Federation. En `8082` se prueban las consultas de Pedidos de forma aislada.

### `PedidoFederado` — pedido, productos y categoría desde dos subgrafos

**Tipo:** Query federada. **Autenticación:** cliente. **Destino requerido:** `POST http://127.0.0.1:4000/graphql`.

```graphql
query PedidoFederado($id: ID! = "o-demo") {
  order(id: $id) {
    id status version totalCents currency
    shipping { city country instructions }
    lines {
      productId quantity unitPriceCents subtotalCents
      product {
        id name warehouseCode shippingEstimateCents
        price { amount currency }
        category { name parent { name } }
      }
    }
  }
}
```

**GraphQL Variables:**

```json
{
  "id": "o-demo"
}
```

### `TarifaPorPeso` — campo de Catálogo completado por Pedidos

**Tipo:** Query federada. **Autenticación:** cliente. **Destino requerido:** router `4000`; no funciona contra Catálogo aislado porque `shippingEstimateCents` pertenece a Pedidos.

```graphql
query TarifaPorPeso($id: ID! = "p-keyboard") {
  product(by: { id: $id }) { id name shippingEstimateCents }
}
```

**GraphQL Variables:**

```json
{
  "id": "p-keyboard"
}
```

### `PedidosFiltrados` — consulta por usuario, estado, fecha y orden

**Tipo:** Query. **Autenticación:** cliente (sólo ve sus pedidos); admin puede ver todos. **Destino:** router `4000` o Pedidos `8082`.

```graphql
query PedidosFiltrados($filtro: OrderFilter, $limite: Int = 10) {
  orders(filter: $filtro, limit: $limite) { id status version createdAt totalCents }
}
```

**GraphQL Variables:**

```json
{
  "filtro": { "status": "PLACED", "sort": "NEWEST" },
  "limite": 10
}
```

### `InformeDeVentas` — agrupación y ranking de ventas

**Tipo:** Query. **Autenticación:** admin. **Destino:** router `4000` o Pedidos `8082`.

```graphql
query InformeDeVentas($filtro: SalesReportFilter) {
  orderSalesReport(filter: $filtro) { productId orderCount units totalCents salesRank }
}
```

**GraphQL Variables:**

```json
{
  "filtro": { "limit": 20 }
}
```

## Mutaciones de Pedidos

### `Comprar` — checkout transaccional e idempotente

**Tipo:** Mutation. **Autenticación:** cliente o admin. **Destino:** router `4000` o Pedidos `8082`.

```graphql
mutation Comprar($input: CheckoutInput!) {
  checkout(input: $input) {
    __typename
    ... on CheckoutSuccess {
      replayed
      order { id status version totalCents lines { productId quantity product { id warehouseCode } } }
    }
    ... on OrderError { code message productId currentVersion }
  }
}
```

**GraphQL Variables:** usa una clave nueva por compra lógica. Reutiliza exactamente la misma clave y datos al reintentar; la respuesta indicará `replayed: true`. Las semillas incluyen existencias para `p-keyboard`.

```json
{
  "input": {
    "idempotencyKey": "postman-compra-2026-001",
    "shipping": {
      "recipient": "Ana Pérez",
      "street": "Calle 10 # 5-20",
      "city": "Bogotá",
      "country": "CO",
      "instructions": "Entregar en recepción"
    },
    "items": [
      { "productId": "p-keyboard", "quantity": 1 }
    ]
  }
}
```

### `CambiarEstado` — transición autorizada con versión esperada

**Tipo:** Mutation. **Autenticación:** admin. **Destino:** router `4000` o Pedidos `8082`.

```graphql
mutation CambiarEstado($input: ChangeOrderStatusInput!) {
  changeOrderStatus(input: $input) {
    __typename
    ... on OrderStatusSuccess { order { id status version lines { productId quantity } } }
    ... on OrderError { code message currentVersion }
  }
}
```

**GraphQL Variables:** el pedido semilla `o-demo` empieza en versión `0`; cada transición exitosa incrementa la versión. Consulta `order` antes de repetir esta mutación.

```json
{
  "input": { "orderId": "o-demo", "expectedVersion": 0, "status": "PAID" }
}
```

## Suscripciones WebSocket de Pedidos

No se envían como `POST` HTTP. En Postman crea una petición **WebSocket**, conecta a `ws://127.0.0.1:8082/graphql`, configura **Authorization → Basic Auth** con el usuario adecuado y usa el subprotocolo `graphql-transport-ws`. Si Postman solicita el encabezado manualmente, añade `Sec-WebSocket-Protocol: graphql-transport-ws` al handshake.

Después de conectar, envía el frame `connection_init` y espera `connection_ack`. A continuación envía el frame `subscribe` con el documento y las variables. Para terminar, envía `complete` con el mismo `id`.

### `EventosDePedidos` — eventos ordenados e interfaz polimórfica

**Tipo:** Subscription. **Autenticación:** cliente para sus propios pedidos, admin para todos. **Destino:** `ws://127.0.0.1:8082/graphql`.

```json
{"type":"connection_init"}
```

```json
{
  "id": "eventos",
  "type": "subscribe",
  "payload": {
    "query": "subscription EventosDePedidos($filtro: OrderEventFilter) { orderEvents(filter: $filtro) { __typename sequence orderId occurredAt kind ... on OrderPlaced { totalCents } ... on OrderStatusChanged { previousStatus status version } } }",
    "variables": { "filtro": { "orderId": "o-demo", "afterSequence": 0 } }
  }
}
```

La secuencia inicial del pedido semilla es `1`; con `afterSequence: 0` se reproduce. Para cerrar:

```json
{"id":"eventos","type":"complete"}
```

### `EstadoDePedido` — cambios de estado de un pedido concreto

**Tipo:** Subscription. **Autenticación:** cliente propietario o admin. **Destino:** `ws://127.0.0.1:8082/graphql`.

```json
{"type":"connection_init"}
```

```json
{
  "id": "estado",
  "type": "subscribe",
  "payload": {
    "query": "subscription EstadoDePedido($id: ID!, $despues: Long) { orderStatusChanged(orderId: $id, afterSequence: $despues) { sequence orderId occurredAt previousStatus status version } }",
    "variables": { "id": "o-demo", "despues": 1 }
  }
}
```

Para recibir un cambio nuevo, deja abierta la suscripción y, desde otra petición HTTP autenticada como admin, ejecuta `CambiarEstado` usando la versión vigente. Cierra el stream así:

```json
{"id":"estado","type":"complete"}
```

## Archivos fuente relacionados

Los ejemplos anteriores también están versionados como documentos GraphQL y variables JSON:

- [Consultas de Catálogo](../contratos/operaciones/publicas/catalogo.graphql)
- [Mutaciones de Catálogo](../contratos/operaciones/publicas/mutaciones-catalogo.graphql)
- [Consultas de Pedidos y Federación](../contratos/operaciones/publicas/pedidos.graphql)
- [Mutaciones de Pedidos](../contratos/operaciones/publicas/mutaciones-pedidos.graphql)
- [Suscripciones](../contratos/operaciones/publicas/suscripciones.graphql)
- [Índice de ejercicios y enlaces a servicios y pruebas](ejercicios.md)
