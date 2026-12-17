# Evidencia de ejecución GraphQL

Captura de Node.js v24.24.0 con el perfil postgres.
Cada bloque conserva la solicitud enviada y el contenido recibido en la ejecución.
El nombre de usuario para peticiones autenticadas es admin. La clave no se registra.

<a id="23-cliente-remoto-error-parcial"></a>

## 23-cliente-remoto-error-parcial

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

X-Correlacion da595c0c-2913-4804-bef2-21eb6ac407ff

Respuesta

```json
{
  "errors": [
    {
      "message": "El servicio de reseñas no está disponible",
      "locations": [
        {
          "line": 1,
          "column": 51
        }
      ],
      "path": [
        "libro",
        "totalResenasRemotas"
      ],
      "extensions": {
        "codigo": "DEPENDENCIA_NO_DISPONIBLE",
        "classification": "INTERNAL_ERROR"
      }
    }
  ],
  "data": {
    "libro": {
      "titulo": "GraphQL práctico",
      "totalResenasRemotas": null
    }
  }
}
```
