# APQ directo en Catálogo

Peticiones capturadas en el subgrafo HTTP de Catálogo. El marcador de GraphQL Java permite que Spring reciba un campo query en las solicitudes que llevan solo el hash.

<a id="35-apq-por-hash"></a>

## 35-apq-por-hash

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "PersistedQueryMarker",
  "extensions": {
    "persistedQuery": {
      "version": 1,
      "sha256Hash": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion 1180ad0b-c0fc-474d-9b02-5f570ebe2c74

Respuesta

```json
{
  "errors": [
    {
      "message": "PersistedQueryNotFound",
      "locations": [],
      "extensions": {
        "persistedQueryId": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738",
        "generatedBy": "graphql-java",
        "classification": "PersistedQueryNotFound"
      }
    }
  ]
}
```


<a id="36-apq-registrar"></a>

## 36-apq-registrar

**POST** http://127.0.0.1:8091/graphql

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

X-Correlacion b53ee96d-4a50-4dca-9ab8-ac2118ec324d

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

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "query": "PersistedQueryMarker",
  "extensions": {
    "persistedQuery": {
      "version": 1,
      "sha256Hash": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738"
    }
  }
}
```

HTTP 200 · application/json.

X-Correlacion c1d3fa6c-cdd8-428e-91eb-ab815674021f

Respuesta

```json
{
  "data": {
    "bienvenido": "Hola, APQ"
  }
}
```


<a id="37-apq-hash-no-coincide"></a>

## 37-apq-hash-no-coincide

**POST** http://127.0.0.1:8091/graphql

Accept application/json

Petición

```json
{
  "extensions": {
    "persistedQuery": {
      "version": 1,
      "sha256Hash": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738"
    }
  },
  "query": "query Otra { versionApi }"
}
```

HTTP 200 · application/json.

X-Correlacion 0de5a21a-4f0f-4055-8475-7611cdc3e609

Respuesta

```json
{
  "errors": [
    {
      "message": "PersistedQueryIdInvalid",
      "locations": [],
      "extensions": {
        "persistedQueryId": "0b30a7615d688fcd7fc07d9bb3cf40991facfce240a5f6f5b1bfdd6aabf31738",
        "classification": "PersistedQueryIdInvalid"
      }
    }
  ]
}
```

