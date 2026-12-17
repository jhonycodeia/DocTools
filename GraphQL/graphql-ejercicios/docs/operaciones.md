# Operaciones GraphQL para copiar

Pega el bloque GraphQL en el editor y el bloque JSON en el panel de variables.
Cuando el documento tenga varias operaciones, selecciona el nombre indicado.
Consulta el destino, las credenciales y la captura en el [índice de ejercicios](ejercicios.md).

<a id="01-inicio"></a>

## 01-inicio

[Cuerpo JSON original](../peticiones/01-inicio.json)

Operación Inicio

```graphql
query Inicio {
  bienvenido
  versionApi
}
```

<a id="02-variables"></a>

## 02-variables

[Cuerpo JSON original](../peticiones/02-variables.json)

Operación LibroPorId

```graphql
query LibroPorId($id: ID! = "l-01") {
  libro(por: { id: $id }) {
    id
    titulo
    publicado
  }
}
```

Variables

```json
{
  "id": "l-01"
}
```

<a id="03-alias-fragmentos"></a>

## 03-alias-fragmentos

[Cuerpo JSON original](../peticiones/03-alias-fragmentos.json)

Operación Comparar

```graphql
query Comparar($detalle: Boolean!, $ocultar: Boolean!) {
  primero: libro(por: { id: "l-01" }) {
    ...Campos
    sinopsis @include(if: $detalle)
  }
  segundo: libro(por: { id: "l-02" }) {
    ...Campos
    isbn @skip(if: $ocultar)
  }
}

fragment Campos on Libro {
  id
  titulo
}
```

Variables

```json
{
  "detalle": true,
  "ocultar": true
}
```

<a id="04-oneof-isbn"></a>

## 04-oneof-isbn

[Cuerpo JSON original](../peticiones/04-oneof-isbn.json)

Operación PorIsbn

```graphql
query PorIsbn($por: BuscarLibro!) {
  libro(por: $por) {
    id
    isbn
    genero
  }
}
```

Variables

```json
{
  "por": {
    "isbn": "9780000000002"
  }
}
```

<a id="05-oneof-invalido"></a>

## 05-oneof-invalido

[Cuerpo JSON original](../peticiones/05-oneof-invalido.json)

Operación Invalidar

```graphql
query Invalidar($por: BuscarLibro!) {
  libro(por: $por) {
    id
  }
}
```

Variables

```json
{
  "por": {
    "id": "l-01",
    "isbn": "9780000000001"
  }
}
```

<a id="06-pagina"></a>

## 06-pagina

[Cuerpo JSON original](../peticiones/06-pagina.json)

Operación Pagina

```graphql
query Pagina($first: Int!, $after: String) {
  libros(first: $first, after: $after) {
    edges {
      cursor
      node {
        id
        titulo
      }
    }
    pageInfo {
      hasNextPage
      endCursor
    }
  }
}
```

Variables

```json
{
  "first": 1
}
```

<a id="07-siguiente-pagina"></a>

## 07-siguiente-pagina

[Cuerpo JSON original](../peticiones/07-siguiente-pagina.json)

Operación Siguiente

```graphql
query Siguiente($after: String!) {
  libros(first: 1, after: $after) {
    nodes {
      id
      titulo
    }
    pageInfo {
      hasNextPage
    }
  }
}
```

Variables

```json
{
  "after": "djE6dG9kb3M6bC0wMQ"
}
```

<a id="08-filtro"></a>

## 08-filtro

[Cuerpo JSON original](../peticiones/08-filtro.json)

Operación PorGenero

```graphql
query PorGenero($tipo: Genero!) {
  libros(genero: $tipo) {
    nodes {
      id
      titulo
      sinopsis
    }
  }
}
```

Variables

```json
{
  "tipo": "FICCION"
}
```

<a id="09-interface"></a>

## 09-interface

[Cuerpo JSON original](../peticiones/09-interface.json)

Operación Nodos

```graphql
query Nodos {
  nodo(id: "a-01") {
    id
    __typename
    ... on Autor {
      nombre
    }
  }
}
```

<a id="10-union"></a>

## 10-union

[Cuerpo JSON original](../peticiones/10-union.json)

Operación Buscar

```graphql
query Buscar {
  buscarResultado(id: "l-01") {
    __typename
    ... on Libro {
      titulo
    }
    ... on Autor {
      nombre
    }
  }
}
```

<a id="11-directiva-servidor"></a>

## 11-directiva-servidor

[Cuerpo JSON original](../peticiones/11-directiva-servidor.json)

Operación Destacar

```graphql
query Destacar {
  libro(por: { id: "l-01" }) {
    titulo
    tituloDestacado
  }
}
```

<a id="12-introspeccion"></a>

## 12-introspeccion

[Cuerpo JSON original](../peticiones/12-introspeccion.json)

Operación Contrato

```graphql
query Contrato {
  __type(name: "Libro") {
    kind
    name
    fields(includeDeprecated: true) {
      name
      isDeprecated
      deprecationReason
    }
  }
}
```

<a id="12a-escalar-introspeccion"></a>

## 12a-escalar-introspeccion

[Cuerpo JSON original](../peticiones/12a-escalar-introspeccion.json)

Operación Escalar

```graphql
query Escalar {
  __type(name: "Fecha") {
    name
    specifiedByURL
  }
}
```

<a id="12b-oneof-introspeccion"></a>

## 12b-oneof-introspeccion

[Cuerpo JSON original](../peticiones/12b-oneof-introspeccion.json)

Operación TipoEntrada

```graphql
query TipoEntrada {
  __type(name: "BuscarLibro") {
    name
    isOneOf
  }
}
```

<a id="13-batchmapping"></a>

## 13-batchmapping

[Cuerpo JSON original](../peticiones/13-batchmapping.json)

Operación Autores

```graphql
query Autores {
  libros {
    nodes {
      id
      autor {
        id
        nombre
      }
    }
  }
}
```

<a id="14-dataloader-explicito"></a>

## 14-dataloader-explicito

[Cuerpo JSON original](../peticiones/14-dataloader-explicito.json)

Operación AutoresExplicitos

```graphql
query AutoresExplicitos {
  libros {
    nodes {
      id
      autorAlternativo {
        nombre
      }
    }
  }
}
```

<a id="15-contexto"></a>

## 15-contexto

[Cuerpo JSON original](../peticiones/15-contexto.json)

Operación Contexto

```graphql
query Contexto {
  correlacion
  normal: libro(por: { id: "l-01" }) {
    origen
  }
  detalle: vistaLibro(id: "l-01") {
    origen
  }
}
```

<a id="16-campo-invalido"></a>

## 16-campo-invalido

[Cuerpo JSON original](../peticiones/16-campo-invalido.json)

Operación Invalida

```graphql
query Invalida {
  libro(por: { id: "l-01" }) {
    campoInexistente
  }
}
```

<a id="17-seleccionar-operacion"></a>

## 17-seleccionar-operacion

[Cuerpo JSON original](../peticiones/17-seleccionar-operacion.json)

Operación Segunda

```graphql
query Primera {
  versionApi
}

query Segunda($nombre: String!) {
  bienvenido(nombre: $nombre)
}
```

Variables

```json
{
  "nombre": "Ada"
}
```

<a id="18-cursor-invalido"></a>

## 18-cursor-invalido

[Cuerpo JSON original](../peticiones/18-cursor-invalido.json)

Operación CursorInvalido

```graphql
query CursorInvalido {
  libros(after: "???") {
    nodes {
      id
    }
  }
}
```

<a id="19-alta"></a>

## 19-alta

[Cuerpo JSON original](../peticiones/19-alta.json)

Operación Alta

```graphql
mutation Alta($entrada: NuevoLibro!) {
  registrarLibro(entrada: $entrada) {
    id
    titulo
    isbn
    sinopsis
    version
    publicado
  }
}
```

Variables

```json
{
  "entrada": {
    "isbn": "9780000000999",
    "titulo": "Aprender GraphQL",
    "sinopsis": "Ejercicio de escritura",
    "genero": "TECNOLOGIA",
    "publicado": "2026-12-17",
    "autorId": "a-01"
  }
}
```

<a id="20-edicion-conservar"></a>

## 20-edicion-conservar

[Cuerpo JSON original](../peticiones/20-edicion-conservar.json)

Operación Editar

```graphql
mutation Editar($entrada: ParcheLibro!) {
  editarLibro(entrada: $entrada) {
    id
    titulo
    sinopsis
    version
  }
}
```

Variables

```json
{
  "entrada": {
    "id": "l-01",
    "versionEsperada": 0,
    "titulo": "Título revisado"
  }
}
```

<a id="21-edicion-borrar"></a>

## 21-edicion-borrar

[Cuerpo JSON original](../peticiones/21-edicion-borrar.json)

Operación BorrarSinopsis

```graphql
mutation BorrarSinopsis($entrada: ParcheLibro!) {
  editarLibro(entrada: $entrada) {
    id
    sinopsis
    version
  }
}
```

Variables

```json
{
  "entrada": {
    "id": "l-01",
    "versionEsperada": 1,
    "sinopsis": null
  }
}
```

<a id="22-fecha-invalida"></a>

## 22-fecha-invalida

[Cuerpo JSON original](../peticiones/22-fecha-invalida.json)

Operación FechaInvalida

```graphql
mutation FechaInvalida {
  registrarLibro(
    entrada: {
      isbn: "9780000000998"
      titulo: "Ejemplo"
      genero: FICCION
      publicado: "2026-02-30"
      autorId: "a-01"
    }
  ) {
    id
  }
}
```

<a id="23-cliente-remoto"></a>

## 23-cliente-remoto

[Cuerpo JSON original](../peticiones/23-cliente-remoto.json)

Operación Resumen

```graphql
query Resumen {
  libro(por: { id: "l-01" }) {
    titulo
    totalResenasRemotas
  }
}
```

<a id="24-resenas"></a>

## 24-resenas

[Cuerpo JSON original](../peticiones/24-resenas.json)

Operación Resena

```graphql
query Resena {
  resena(id: "r-01") {
    estrellas
    comentario
    libro {
      id
    }
  }
  contarResenas(libroId: "l-01")
}
```

<a id="25-entidades"></a>

## 25-entidades

[Cuerpo JSON original](../peticiones/25-entidades.json)

Operación Entidades

```graphql
query Entidades($refs: [_Any!]!) {
  _entities(representations: $refs) {
    ... on Libro {
      id
      titulo
    }
  }
}
```

Variables

```json
{
  "refs": [
    {
      "__typename": "Libro",
      "id": "l-01"
    },
    {
      "__typename": "Libro",
      "id": "l-02"
    }
  ]
}
```

<a id="26-federacion"></a>

## 26-federacion

[Cuerpo JSON original](../peticiones/26-federacion.json)

Operación LibroFederado

```graphql
query LibroFederado {
  libro(por: { id: "l-01" }) {
    id
    titulo
    autor {
      nombre
    }
    resenas {
      estrellas
      comentario
    }
  }
}
```

<a id="27-federacion-inversa"></a>

## 27-federacion-inversa

[Cuerpo JSON original](../peticiones/27-federacion-inversa.json)

Operación ResenaFederada

```graphql
query ResenaFederada {
  resena(id: "r-01") {
    comentario
    libro {
      id
      titulo
    }
  }
}
```

<a id="28-pulso"></a>

## 28-pulso

[Cuerpo JSON original](../peticiones/28-pulso.json)

Operación Pulso

```graphql
subscription Pulso($cantidad: Int!) {
  pulso(cantidad: $cantidad)
}
```

Variables

```json
{
  "cantidad": 3
}
```

<a id="29-cambio"></a>

## 29-cambio

[Cuerpo JSON original](../peticiones/29-cambio.json)

Operación EnVivo

```graphql
subscription EnVivo($id: ID) {
  libroCambiado(id: $id) {
    tipo
    libro {
      id
      titulo
      version
    }
  }
}
```

Variables

```json
{
  "id": "l-01"
}
```

<a id="30-complejidad"></a>

## 30-complejidad

[Cuerpo JSON original](../peticiones/30-complejidad.json)

Operación Costosa

```graphql
query Costosa {
  libros(first: 20) {
    edges {
      cursor
      node {
        id
        isbn
        titulo
        sinopsis
        publicado
        genero
        version
        autor {
          id
          nombre
        }
      }
    }
  }
}
```

<a id="31-no-encontrado"></a>

## 31-no-encontrado

[Cuerpo JSON original](../peticiones/31-no-encontrado.json)

Operación Nulabilidad

```graphql
query Nulabilidad {
  ausente: libro(por: { id: "l-99" }) {
    id
  }
  presente: libro(por: { id: "l-02" }) {
    id
    sinopsis
  }
}
```

<a id="32-validacion-bean"></a>

## 32-validacion-bean

[Cuerpo JSON original](../peticiones/32-validacion-bean.json)

Operación Invalida

```graphql
mutation Invalida {
  registrarLibro(
    entrada: {
      isbn: "123"
      titulo: ""
      genero: FICCION
      publicado: "2026-02-28"
      autorId: "a-01"
    }
  ) {
    id
  }
}
```
