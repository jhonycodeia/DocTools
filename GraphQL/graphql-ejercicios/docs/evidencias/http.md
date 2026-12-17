# Evidencia de ejecución GraphQL

Captura de Node.js v24.24.0 con el perfil postgres.
Cada bloque conserva la solicitud enviada y el contenido recibido en la ejecución.
El nombre de usuario para peticiones autenticadas es admin. La clave no se registra.

<a id="01-inicio"></a>

## 01-inicio

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Inicio { bienvenido versionApi }",
  "operationName": "Inicio"
}
```

HTTP 200 · application/json.

X-Correlacion b5bd4cc4-6cf7-4168-84d4-51b298972acd

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, lectora",
    "versionApi": "1.0"
  }
}
```

<a id="02-variables"></a>

## 02-variables

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query LibroPorId($id: ID! = \"l-01\") { libro(por: {id: $id}) { id titulo publicado } }",
  "operationName": "LibroPorId",
  "variables": {
    "id": "l-01"
  }
}
```

HTTP 200 · application/json.

X-Correlacion 43794b03-cfc4-40ed-9ddb-e4c7435804a6

Respuesta

```json
{
  "data": {
    "libro": {
      "id": "l-01",
      "titulo": "GraphQL práctico",
      "publicado": "2025-04-03"
    }
  }
}
```

<a id="03-alias-fragmentos"></a>

## 03-alias-fragmentos

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Comparar($detalle: Boolean!, $ocultar: Boolean!) {\n  primero: libro(por: {id: \"l-01\"}) { ...Campos sinopsis @include(if: $detalle) }\n  segundo: libro(por: {id: \"l-02\"}) { ...Campos isbn @skip(if: $ocultar) }\n}\nfragment Campos on Libro { id titulo }",
  "operationName": "Comparar",
  "variables": {
    "detalle": true,
    "ocultar": true
  }
}
```

HTTP 200 · application/json.

X-Correlacion 59da612a-acb4-4136-80c3-b49b94379bb3

Respuesta

```json
{
  "data": {
    "primero": {
      "id": "l-01",
      "titulo": "GraphQL práctico",
      "sinopsis": "Contratos y resolvers"
    },
    "segundo": {
      "id": "l-02",
      "titulo": "La ciudad de papel"
    }
  }
}
```

<a id="04-oneof-isbn"></a>

## 04-oneof-isbn

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query PorIsbn($por: BuscarLibro!) { libro(por: $por) { id isbn genero } }",
  "operationName": "PorIsbn",
  "variables": {
    "por": {
      "isbn": "9780000000002"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion 17c643e7-ffd7-483b-b915-fefb42b92034

Respuesta

```json
{
  "data": {
    "libro": {
      "id": "l-02",
      "isbn": "9780000000002",
      "genero": "FICCION"
    }
  }
}
```

<a id="05-oneof-invalido"></a>

## 05-oneof-invalido

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Invalidar($por: BuscarLibro!) { libro(por: $por) { id } }",
  "operationName": "Invalidar",
  "variables": {
    "por": {
      "id": "l-01",
      "isbn": "9780000000001"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion f95bd079-f4af-4262-b660-c7078cb36fed

Respuesta

```json
{
  "errors": [
    {
      "message": "Exactly one key must be specified for OneOf type 'BuscarLibro'.",
      "extensions": {
        "classification": "ValidationError"
      }
    }
  ]
}
```

<a id="06-pagina"></a>

## 06-pagina

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Pagina($first: Int!, $after: String) {\n  libros(first: $first, after: $after) { edges { cursor node { id titulo } } pageInfo { hasNextPage endCursor } }\n}",
  "operationName": "Pagina",
  "variables": {
    "first": 1
  }
}
```

HTTP 200 · application/json.

X-Correlacion 583e5f0c-c2c5-451b-9c3b-917796496f2d

Respuesta

```json
{
  "data": {
    "libros": {
      "edges": [
        {
          "cursor": "djE6dG9kb3M6NDc1ZDc4YzYtZTkxOC00Y2FiLWJmZjQtN2M2ZWE3NWFhYTc1",
          "node": {
            "id": "475d78c6-e918-4cab-bff4-7c6ea75aaa75",
            "titulo": "Título revisado"
          }
        }
      ],
      "pageInfo": {
        "hasNextPage": true,
        "endCursor": "djE6dG9kb3M6NDc1ZDc4YzYtZTkxOC00Y2FiLWJmZjQtN2M2ZWE3NWFhYTc1"
      }
    }
  }
}
```

<a id="07-siguiente-pagina"></a>

## 07-siguiente-pagina

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Siguiente($after: String!) { libros(first: 1, after: $after) { nodes { id titulo } pageInfo { hasNextPage } } }",
  "operationName": "Siguiente",
  "variables": {
    "after": "djE6dG9kb3M6NDc1ZDc4YzYtZTkxOC00Y2FiLWJmZjQtN2M2ZWE3NWFhYTc1"
  }
}
```

HTTP 200 · application/json.

X-Correlacion 11281035-bc8b-400b-ac16-ea8ce651ea2c

Respuesta

```json
{
  "data": {
    "libros": {
      "nodes": [
        {
          "id": "7bb86db1-9f85-4c67-965c-cf2370714a69",
          "titulo": "Título revisado"
        }
      ],
      "pageInfo": {
        "hasNextPage": true
      }
    }
  }
}
```

<a id="08-filtro"></a>

## 08-filtro

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query PorGenero($tipo: Genero!) { libros(genero: $tipo) { nodes { id titulo sinopsis } } }",
  "operationName": "PorGenero",
  "variables": {
    "tipo": "FICCION"
  }
}
```

HTTP 200 · application/json.

X-Correlacion ec401ef9-d78d-4aac-9da4-b6c6d92f8e6b

Respuesta

```json
{
  "data": {
    "libros": {
      "nodes": [
        {
          "id": "l-02",
          "titulo": "La ciudad de papel",
          "sinopsis": null
        }
      ]
    }
  }
}
```

<a id="09-interface"></a>

## 09-interface

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Nodos { nodo(id: \"a-01\") { id __typename ... on Autor { nombre } } }",
  "operationName": "Nodos"
}
```

HTTP 200 · application/json.

X-Correlacion 54c62372-179f-471a-a2e6-9d013636aae9

Respuesta

```json
{
  "data": {
    "nodo": {
      "id": "a-01",
      "__typename": "Autor",
      "nombre": "Ada Salas"
    }
  }
}
```

<a id="10-union"></a>

## 10-union

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Buscar { buscarResultado(id: \"l-01\") { __typename ... on Libro { titulo } ... on Autor { nombre } } }",
  "operationName": "Buscar"
}
```

HTTP 200 · application/json.

X-Correlacion ad50c73c-5fc0-4d03-b95b-a8b13190d759

Respuesta

```json
{
  "data": {
    "buscarResultado": {
      "__typename": "Libro",
      "titulo": "GraphQL práctico"
    }
  }
}
```

<a id="11-directiva-servidor"></a>

## 11-directiva-servidor

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Destacar { libro(por: {id: \"l-01\"}) { titulo tituloDestacado } }",
  "operationName": "Destacar"
}
```

HTTP 200 · application/json.

X-Correlacion a5a193a9-a9d8-4ad4-b525-be710de5822c

Respuesta

```json
{
  "data": {
    "libro": {
      "titulo": "GraphQL práctico",
      "tituloDestacado": "GRAPHQL PRÁCTICO"
    }
  }
}
```

<a id="12-introspeccion"></a>

## 12-introspeccion

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Contrato { __type(name: \"Libro\") { kind name fields(includeDeprecated: true) { name isDeprecated deprecationReason } } }",
  "operationName": "Contrato"
}
```

HTTP 200 · application/json.

X-Correlacion 2634d79b-bc24-4341-941f-db6d756a6928

Respuesta

```json
{
  "data": {
    "__type": {
      "kind": "OBJECT",
      "name": "Libro",
      "fields": [
        {
          "name": "id",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "isbn",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "titulo",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "nombre",
          "isDeprecated": true,
          "deprecationReason": "Usa titulo."
        },
        {
          "name": "tituloDestacado",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "sinopsis",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "genero",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "publicado",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "version",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "autor",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "autorAlternativo",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "origen",
          "isDeprecated": false,
          "deprecationReason": null
        },
        {
          "name": "totalResenasRemotas",
          "isDeprecated": false,
          "deprecationReason": null
        }
      ]
    }
  }
}
```

<a id="12a-escalar-introspeccion"></a>

## 12a-escalar-introspeccion

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Escalar { __type(name: \"Fecha\") { name specifiedByURL } }",
  "operationName": "Escalar"
}
```

HTTP 200 · application/json.

X-Correlacion 052b971a-78f3-431d-8eb4-d01fa6292316

Respuesta

```json
{
  "data": {
    "__type": {
      "name": "Fecha",
      "specifiedByURL": "https://www.rfc-editor.org/rfc/rfc3339#section-5.6"
    }
  }
}
```

<a id="12b-oneof-introspeccion"></a>

## 12b-oneof-introspeccion

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query TipoEntrada { __type(name: \"BuscarLibro\") { name isOneOf } }",
  "operationName": "TipoEntrada"
}
```

HTTP 200 · application/json.

X-Correlacion 0561ba4d-9668-4015-a955-f6f84ff44ed2

Respuesta

```json
{
  "data": {
    "__type": {
      "name": "BuscarLibro",
      "isOneOf": true
    }
  }
}
```

<a id="13-batchmapping"></a>

## 13-batchmapping

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Autores { libros { nodes { id autor { id nombre } } } }",
  "operationName": "Autores"
}
```

HTTP 200 · application/json.

X-Correlacion 642a5774-6ac2-4d28-ba2a-ed8f0f9dc901

Respuesta

```json
{
  "data": {
    "libros": {
      "nodes": [
        {
          "id": "475d78c6-e918-4cab-bff4-7c6ea75aaa75",
          "autor": {
            "id": "a-01",
            "nombre": "Ada Salas"
          }
        },
        {
          "id": "7bb86db1-9f85-4c67-965c-cf2370714a69",
          "autor": {
            "id": "a-01",
            "nombre": "Ada Salas"
          }
        },
        {
          "id": "ed31cfc4-9dd4-46de-b754-024b2295a633",
          "autor": {
            "id": "a-01",
            "nombre": "Ada Salas"
          }
        }
      ]
    }
  }
}
```

<a id="14-dataloader-explicito"></a>

## 14-dataloader-explicito

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query AutoresExplicitos { libros { nodes { id autorAlternativo { nombre } } } }",
  "operationName": "AutoresExplicitos"
}
```

HTTP 200 · application/json.

X-Correlacion 1a8c7f47-24f1-4998-8c68-6e699f93bccd

Respuesta

```json
{
  "data": {
    "libros": {
      "nodes": [
        {
          "id": "475d78c6-e918-4cab-bff4-7c6ea75aaa75",
          "autorAlternativo": {
            "nombre": "Ada Salas"
          }
        },
        {
          "id": "7bb86db1-9f85-4c67-965c-cf2370714a69",
          "autorAlternativo": {
            "nombre": "Ada Salas"
          }
        },
        {
          "id": "ed31cfc4-9dd4-46de-b754-024b2295a633",
          "autorAlternativo": {
            "nombre": "Ada Salas"
          }
        }
      ]
    }
  }
}
```

<a id="15-contexto"></a>

## 15-contexto

**POST** http://127.0.0.1:8091/graphql

Accept application/json

```json
{
  "X-Correlacion": "consulta-001"
}
```

Petición

```json
{
  "query": "query Contexto { correlacion normal: libro(por: {id:\"l-01\"}) { origen } detalle: vistaLibro(id:\"l-01\") { origen } }",
  "operationName": "Contexto"
}
```

HTTP 200 · application/json.

X-Correlacion consulta-001

Respuesta

```json
{
  "data": {
    "correlacion": "consulta-001",
    "normal": {
      "origen": "catalogo"
    },
    "detalle": {
      "origen": "vista-detallada"
    }
  }
}
```

<a id="16-campo-invalido"></a>

## 16-campo-invalido

**POST** http://127.0.0.1:8091/graphql

Accept application/graphql-response+json

Petición

```json
{
  "query": "query Invalida { libro(por: {id: \"l-01\"}) { campoInexistente } }",
  "operationName": "Invalida"
}
```

HTTP 400 · application/graphql-response+json.

X-Correlacion c1306972-baa1-43ee-98da-e787e0bc06b8

Respuesta

```json
{
  "errors": [
    {
      "message": "Validation error (FieldUndefined@[libro/campoInexistente]) : Field 'campoInexistente' in type 'Libro' is undefined",
      "locations": [
        {
          "line": 1,
          "column": 45
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    }
  ]
}
```

<a id="17-seleccionar-operacion"></a>

## 17-seleccionar-operacion

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Primera { versionApi }\nquery Segunda($nombre: String!) { bienvenido(nombre: $nombre) }",
  "operationName": "Segunda",
  "variables": {
    "nombre": "Ada"
  }
}
```

HTTP 200 · application/json.

X-Correlacion 32c8d75d-5f53-4f86-8cf8-9e02fc301362

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, Ada"
  }
}
```

<a id="18-cursor-invalido"></a>

## 18-cursor-invalido

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query CursorInvalido { libros(after: \"???\") { nodes { id } } }",
  "operationName": "CursorInvalido"
}
```

HTTP 200 · application/json.

X-Correlacion 25c28dd2-e930-4ec5-8d14-e4ce6b3d1861

Respuesta

```json
{
  "errors": [
    {
      "message": "Cursor inválido",
      "locations": [
        {
          "line": 1,
          "column": 24
        }
      ],
      "path": [
        "libros"
      ],
      "extensions": {
        "codigo": "ENTRADA_INVALIDA",
        "classification": "BAD_REQUEST"
      }
    }
  ],
  "data": null
}
```

<a id="30-complejidad"></a>

## 30-complejidad

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Costosa { libros(first: 20) { edges { cursor node { id isbn titulo sinopsis publicado genero version autor { id nombre } } } } }",
  "operationName": "Costosa"
}
```

HTTP 200 · application/json.

X-Correlacion 53a39492-9075-42a9-b935-48563778b6f8

Respuesta

```json
{
  "errors": [
    {
      "message": "maximum query complexity exceeded 261 > 180",
      "extensions": {
        "classification": "ExecutionAborted"
      }
    }
  ]
}
```

<a id="31-no-encontrado"></a>

## 31-no-encontrado

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Nulabilidad { ausente: libro(por: {id:\"l-99\"}) { id } presente: libro(por:{id:\"l-02\"}) { id sinopsis } }",
  "operationName": "Nulabilidad"
}
```

HTTP 200 · application/json.

X-Correlacion 6dbcd57d-9a7f-479a-9ff8-78b768c74758

Respuesta

```json
{
  "data": {
    "ausente": null,
    "presente": {
      "id": "l-02",
      "sinopsis": null
    }
  }
}
```

<a id="23-cliente-remoto"></a>

## 23-cliente-remoto

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Resumen { libro(por: {id: \"l-01\"}) { titulo totalResenasRemotas } }",
  "operationName": "Resumen"
}
```

HTTP 200 · application/json.

X-Correlacion 0778dd8c-a36d-445e-9b86-6973e534b640

Respuesta

```json
{
  "data": {
    "libro": {
      "titulo": "GraphQL práctico",
      "totalResenasRemotas": 2
    }
  }
}
```

<a id="24-resenas"></a>

## 24-resenas

**POST** http://127.0.0.1:8092/graphql

Accept application/json

Petición

```json
{
  "query": "query Resena { resena(id: \"r-01\") { estrellas comentario libro { id } } contarResenas(libroId: \"l-01\") }",
  "operationName": "Resena"
}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "data": {
    "resena": {
      "estrellas": 5,
      "comentario": "Ejemplos claros",
      "libro": {
        "id": "l-01"
      }
    },
    "contarResenas": 2
  }
}
```

<a id="25-entidades"></a>

## 25-entidades

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Entidades($refs: [_Any!]!) { _entities(representations: $refs) { ... on Libro { id titulo } } }",
  "operationName": "Entidades",
  "variables": {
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
}
```

HTTP 200 · application/json.

X-Correlacion 8a0f81c7-9ef2-4588-b85d-7cddfe56d7ed

Respuesta

```json
{
  "data": {
    "_entities": [
      {
        "id": "l-01",
        "titulo": "GraphQL práctico"
      },
      {
        "id": "l-02",
        "titulo": "La ciudad de papel"
      }
    ]
  }
}
```

<a id="26-federacion"></a>

## 26-federacion

**POST** http://127.0.0.1:4090/graphql

Accept application/json

Petición

```json
{
  "query": "query LibroFederado { libro(por: {id: \"l-01\"}) { id titulo autor { nombre } resenas { estrellas comentario } } }",
  "operationName": "LibroFederado"
}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "data": {
    "libro": {
      "id": "l-01",
      "titulo": "GraphQL práctico",
      "autor": {
        "nombre": "Ada Salas"
      },
      "resenas": [
        {
          "estrellas": 5,
          "comentario": "Ejemplos claros"
        },
        {
          "estrellas": 4,
          "comentario": "Buena referencia"
        }
      ]
    }
  }
}
```

<a id="27-federacion-inversa"></a>

## 27-federacion-inversa

**POST** http://127.0.0.1:4090/graphql

Accept application/json

Petición

```json
{
  "query": "query ResenaFederada { resena(id: \"r-01\") { comentario libro { id titulo } } }",
  "operationName": "ResenaFederada"
}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "data": {
    "resena": {
      "comentario": "Ejemplos claros",
      "libro": {
        "id": "l-01",
        "titulo": "GraphQL práctico"
      }
    }
  }
}
```

<a id="33-http-get"></a>

## 33-http-get

**GET** http://127.0.0.1:8091/graphql?query=query+Inicio+%7B+bienvenido+versionApi+%7D&operationName=Inicio

Accept application/json

Petición

```json
{
  "query": "query Inicio { bienvenido versionApi }",
  "operationName": "Inicio"
}
```

HTTP 200 · application/json.

X-Correlacion f1dd1430-9bc3-44d9-bef9-eac254f4acfc

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, lectora",
    "versionApi": "1.0"
  }
}
```

<a id="33-http-query"></a>

## 33-http-query

**QUERY** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "query Inicio { bienvenido versionApi }",
  "operationName": "Inicio"
}
```

HTTP 200 · application/json.

X-Correlacion 368908c1-5e8c-4570-8810-bcbf9a1953e6

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, lectora",
    "versionApi": "1.0"
  }
}
```

<a id="34-get-mutacion"></a>

## 34-get-mutacion

**GET** http://127.0.0.1:8091/graphql?query=mutation+Alta%28%24entrada%3A+NuevoLibro%21%29+%7B+registrarLibro%28entrada%3A+%24entrada%29+%7B+id+titulo+isbn+sinopsis+version+publicado+%7D+%7D&operationName=Alta&variables=%7B%22entrada%22%3A%7B%22isbn%22%3A%229780000000999%22%2C%22titulo%22%3A%22Aprender+GraphQL%22%2C%22sinopsis%22%3A%22Ejercicio+de+escritura%22%2C%22genero%22%3A%22TECNOLOGIA%22%2C%22publicado%22%3A%222026-12-17%22%2C%22autorId%22%3A%22a-01%22%7D%7D

Accept application/json

Petición

```json
{
  "query": "mutation Alta($entrada: NuevoLibro!) { registrarLibro(entrada: $entrada) { id titulo isbn sinopsis version publicado } }",
  "operationName": "Alta",
  "variables": {
    "entrada": {
      "isbn": "9780000000999",
      "titulo": "Aprender GraphQL",
      "sinopsis": "Ejercicio de escritura",
      "genero": "TECNOLOGIA",
      "publicado": "2026-12-17",
      "autorId": "a-01"
    }
  }
}
```

HTTP 405 · application/json.

X-Correlacion 8273baad-3491-4a7d-8a11-cfbc3e9e6cb8

Respuesta

```json
{
  "errors": [
    {
      "message": "Operation type 'MUTATION' is not allowed for this request",
      "extensions": {
        "classification": "OperationNotSupported"
      }
    }
  ]
}
```

<a id="34-query-mutacion"></a>

## 34-query-mutacion

**QUERY** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "mutation Alta($entrada: NuevoLibro!) { registrarLibro(entrada: $entrada) { id titulo isbn sinopsis version publicado } }",
  "operationName": "Alta",
  "variables": {
    "entrada": {
      "isbn": "9780000000999",
      "titulo": "Aprender GraphQL",
      "sinopsis": "Ejercicio de escritura",
      "genero": "TECNOLOGIA",
      "publicado": "2026-12-17",
      "autorId": "a-01"
    }
  }
}
```

HTTP 422 · application/json.

X-Correlacion f1faa3b7-1681-4bbd-8e8f-d5ef542470a4

Respuesta

```json
{
  "errors": [
    {
      "message": "Operation type 'MUTATION' is not allowed for this request",
      "extensions": {
        "classification": "OperationNotSupported"
      }
    }
  ]
}
```

<a id="28-pulso-sse"></a>

## 28-pulso-sse

**POST** http://127.0.0.1:8091/graphql

Accept text/event-stream

Petición

```json
{
  "query": "subscription Pulso($cantidad: Int!) { pulso(cantidad: $cantidad) }",
  "operationName": "Pulso",
  "variables": {
    "cantidad": 3
  }
}
```

HTTP 200 · text/event-stream.

Respuesta

```text
event:next
data: {"data":{"pulso":1}}

event:next
data: {"data":{"pulso":2}}

event:next
data: {"data":{"pulso":3}}

event:complete
data: 


```

<a id="35-apq-por-hash"></a>

## 35-apq-por-hash

**POST** http://127.0.0.1:4090/graphql

Accept application/json

Petición

```json
{
  "extensions": {
    "persistedQuery": {
      "version": 1,
      "sha256Hash": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738"
    }
  }
}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "data": null,
  "errors": [
    {
      "message": "PersistedQueryNotFound",
      "extensions": {
        "code": "PERSISTED_QUERY_NOT_FOUND"
      }
    }
  ]
}
```

<a id="36-apq-registrar"></a>

## 36-apq-registrar

**POST** http://127.0.0.1:4090/graphql

Accept application/json

Petición

```json
{
  "query": "query Cache { bienvenido(nombre: \"APQ\") }",
  "extensions": {
    "persistedQuery": {
      "version": 1,
      "sha256Hash": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738"
    }
  }
}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, APQ"
  }
}
```

<a id="37-apq-acierto"></a>

## 37-apq-acierto

**POST** http://127.0.0.1:4090/graphql

Accept application/json

Petición

```json
{
  "extensions": {
    "persistedQuery": {
      "version": 1,
      "sha256Hash": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738"
    }
  }
}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, APQ"
  }
}
```

<a id="22-fecha-invalida"></a>

## 22-fecha-invalida

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation FechaInvalida { registrarLibro(entrada: {isbn: \"9780000000998\", titulo: \"Ejemplo\", genero: FICCION, publicado: \"2026-02-30\", autorId: \"a-01\"}) { id } }",
  "operationName": "FechaInvalida"
}
```

HTTP 200 · application/json.

X-Correlacion 34da5cb8-453f-4c0a-9d2d-10cb2928aeb2

Respuesta

```json
{
  "errors": [
    {
      "message": "Validation error (WrongType@[registrarLibro]) : argument 'entrada.publicado' with value 'StringValue{value='2026-02-30'}' is not a valid 'Fecha' - Fecha debe ser AAAA-MM-DD y existir",
      "locations": [
        {
          "line": 1,
          "column": 41
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    }
  ]
}
```

<a id="32-validacion-bean"></a>

## 32-validacion-bean

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation Invalida { registrarLibro(entrada: {isbn: \"123\", titulo: \"\", genero: FICCION, publicado: \"2026-02-28\", autorId: \"a-01\"}) { id } }",
  "operationName": "Invalida"
}
```

HTTP 200 · application/json.

X-Correlacion 80b758a1-c974-4070-9bb6-08cbeab42c8c

Respuesta

```json
{
  "errors": [
    {
      "message": "Revisa los datos de entrada",
      "locations": [
        {
          "line": 1,
          "column": 21
        }
      ],
      "path": [
        "registrarLibro"
      ],
      "extensions": {
        "codigo": "ENTRADA_INVALIDA",
        "classification": "BAD_REQUEST"
      }
    }
  ],
  "data": {
    "registrarLibro": null
  }
}
```

<a id="19-alta-sin-credenciales"></a>

## 19-alta-sin-credenciales

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "mutation Alta($entrada: NuevoLibro!) { registrarLibro(entrada: $entrada) { id titulo isbn sinopsis version publicado } }",
  "operationName": "Alta",
  "variables": {
    "entrada": {
      "isbn": "9780000000999",
      "titulo": "Aprender GraphQL",
      "sinopsis": "Ejercicio de escritura",
      "genero": "TECNOLOGIA",
      "publicado": "2026-12-17",
      "autorId": "a-01"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion 3456f9f2-4172-4338-a5eb-3544989a4f15

Respuesta

```json
{
  "errors": [
    {
      "message": "Necesitas el rol ADMIN",
      "locations": [
        {
          "line": 1,
          "column": 40
        }
      ],
      "path": [
        "registrarLibro"
      ],
      "extensions": {
        "codigo": "SIN_PERMISO",
        "classification": "FORBIDDEN"
      }
    }
  ],
  "data": {
    "registrarLibro": null
  }
}
```

<a id="19-alta"></a>

## 19-alta

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation Alta($entrada: NuevoLibro!) { registrarLibro(entrada: $entrada) { id titulo isbn sinopsis version publicado } }",
  "operationName": "Alta",
  "variables": {
    "entrada": {
      "isbn": "9782417745776",
      "titulo": "Aprender GraphQL",
      "sinopsis": "Ejercicio de escritura",
      "genero": "TECNOLOGIA",
      "publicado": "2026-12-17",
      "autorId": "a-01"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion d4d9bfa3-7e3d-4bbb-a763-7c487efaff67

Respuesta

```json
{
  "data": {
    "registrarLibro": {
      "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
      "titulo": "Aprender GraphQL",
      "isbn": "9782417745776",
      "sinopsis": "Ejercicio de escritura",
      "version": 0,
      "publicado": "2026-12-17"
    }
  }
}
```

<a id="19-alta-isbn-duplicado"></a>

## 19-alta-isbn-duplicado

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation Alta($entrada: NuevoLibro!) { registrarLibro(entrada: $entrada) { id titulo isbn sinopsis version publicado } }",
  "operationName": "Alta",
  "variables": {
    "entrada": {
      "isbn": "9782417745776",
      "titulo": "Aprender GraphQL",
      "sinopsis": "Ejercicio de escritura",
      "genero": "TECNOLOGIA",
      "publicado": "2026-12-17",
      "autorId": "a-01"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion 21eb4feb-3833-4b4e-8fa4-47d0517fba43

Respuesta

```json
{
  "errors": [
    {
      "message": "El ISBN ya está registrado",
      "locations": [
        {
          "line": 1,
          "column": 40
        }
      ],
      "path": [
        "registrarLibro"
      ],
      "extensions": {
        "codigo": "CONFLICTO",
        "classification": "BAD_REQUEST"
      }
    }
  ],
  "data": {
    "registrarLibro": null
  }
}
```

<a id="20-edicion-conservar"></a>

## 20-edicion-conservar

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation Editar($entrada: ParcheLibro!) { editarLibro(entrada: $entrada) { id titulo sinopsis version } }",
  "operationName": "Editar",
  "variables": {
    "entrada": {
      "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
      "versionEsperada": 0,
      "titulo": "Título revisado"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion d183ddf6-946a-42b2-a134-93cac4042889

Respuesta

```json
{
  "data": {
    "editarLibro": {
      "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
      "titulo": "Título revisado",
      "sinopsis": "Ejercicio de escritura",
      "version": 1
    }
  }
}
```

<a id="20-edicion-version-antigua"></a>

## 20-edicion-version-antigua

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation Editar($entrada: ParcheLibro!) { editarLibro(entrada: $entrada) { id titulo sinopsis version } }",
  "operationName": "Editar",
  "variables": {
    "entrada": {
      "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
      "versionEsperada": 0,
      "titulo": "Título revisado"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion 716f7568-f020-44e6-907a-aa4c11647bf4

Respuesta

```json
{
  "errors": [
    {
      "message": "La versión del libro cambió",
      "locations": [
        {
          "line": 1,
          "column": 43
        }
      ],
      "path": [
        "editarLibro"
      ],
      "extensions": {
        "codigo": "CONFLICTO",
        "classification": "BAD_REQUEST"
      }
    }
  ],
  "data": {
    "editarLibro": null
  }
}
```

<a id="21-edicion-borrar"></a>

## 21-edicion-borrar

**POST** http://127.0.0.1:8091/graphql

Accept application/json · Basic Auth

Petición

```json
{
  "query": "mutation BorrarSinopsis($entrada: ParcheLibro!) { editarLibro(entrada: $entrada) { id sinopsis version } }",
  "operationName": "BorrarSinopsis",
  "variables": {
    "entrada": {
      "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
      "versionEsperada": 1,
      "sinopsis": null
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion 62f38584-24a6-4ad5-8996-14663f3b2378

Respuesta

```json
{
  "data": {
    "editarLibro": {
      "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
      "sinopsis": null,
      "version": 2
    }
  }
}
```

<a id="29-websocket"></a>

## 29-websocket

**WebSocket** ws://127.0.0.1:8091/graphql

Petición

```json
[
  {
    "type": "connection_init"
  },
  {
    "id": "cambio",
    "type": "subscribe",
    "payload": {
      "query": "subscription EnVivo($id: ID) { libroCambiado(id: $id) { tipo libro { id titulo version } } }",
      "operationName": "EnVivo",
      "variables": {
        "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17"
      }
    }
  },
  {
    "id": "pulso",
    "type": "subscribe",
    "payload": {
      "query": "subscription Pulso($cantidad: Int!) { pulso(cantidad: $cantidad) }",
      "operationName": "Pulso",
      "variables": {
        "cantidad": 3
      }
    }
  },
  {
    "id": "cambio",
    "type": "complete"
  }
]
```

Respuesta

```json
[
  {
    "id": null,
    "payload": {},
    "type": "connection_ack"
  },
  {
    "id": "pulso",
    "payload": {
      "data": {
        "pulso": 1
      }
    },
    "type": "next"
  },
  {
    "id": "pulso",
    "payload": {
      "data": {
        "pulso": 2
      }
    },
    "type": "next"
  },
  {
    "id": "pulso",
    "payload": {
      "data": {
        "pulso": 3
      }
    },
    "type": "next"
  },
  {
    "id": "pulso",
    "payload": {},
    "type": "complete"
  },
  {
    "id": "cambio",
    "payload": {
      "data": {
        "libroCambiado": {
          "tipo": "EDICION",
          "libro": {
            "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
            "titulo": "Título revisado",
            "version": 1
          }
        }
      }
    },
    "type": "next"
  },
  {
    "id": "cambio",
    "payload": {
      "data": {
        "libroCambiado": {
          "tipo": "EDICION",
          "libro": {
            "id": "79b4bfe6-2214-4dc6-831f-3977898a3e17",
            "titulo": "Título revisado",
            "version": 2
          }
        }
      }
    },
    "type": "next"
  }
]
```

<a id="38-metrica-graphql-request"></a>

## 38-metrica-graphql-request

**GET** http://127.0.0.1:8091/actuator/metrics/graphql.request

Accept application/json

Petición

```json
{}
```

HTTP 200 · application/json.

Respuesta

```json
{
  "availableTags": [
    {
      "tag": "graphql.outcome",
      "values": [
        "REQUEST_ERROR",
        "SUCCESS"
      ]
    },
    {
      "tag": "graphql.operation.type",
      "values": [
        "mutation",
        "subscription",
        "operation",
        "query"
      ]
    },
    {
      "tag": "error",
      "values": [
        "none"
      ]
    }
  ],
  "baseUnit": "seconds",
  "measurements": [
    {
      "statistic": "COUNT",
      "value": 43
    },
    {
      "statistic": "TOTAL_TIME",
      "value": 1.5801830000000001
    },
    {
      "statistic": "MAX",
      "value": 0.5715954
    }
  ],
  "name": "graphql.request"
}
```
