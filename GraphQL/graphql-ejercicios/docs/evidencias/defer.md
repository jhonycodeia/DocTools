# `@defer` en GraphQL Java 26.2

La ejecución del ejercicio imprime dos mapas del motor. El documento se entrega mediante `ExecutionInput` y el parche se consume desde `IncrementalExecutionResult.getIncrementalItemPublisher()`. [Prueba reproducible](../../servicios/catalogo/src/test/java/com/doctools/ejercicios/catalogo/EntregaIncrementalTest.java).

```graphql
{
  ficha {
    titulo
    ... @defer(label: "detalle") {
      sinopsis
    }
  }
}
```

Resultado inicial, serializado a JSON:

```json
{
  "data": { "ficha": { "titulo": "GraphQL práctico" } },
  "hasNext": true
}
```

Parche emitido por el motor:

```json
{
  "hasNext": false,
  "incremental": [
    {
      "path": ["ficha"],
      "label": "detalle",
      "data": { "sinopsis": "Contratos y resolvers" }
    }
  ]
}
```
