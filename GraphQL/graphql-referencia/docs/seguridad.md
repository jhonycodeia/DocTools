# Seguridad, límites y cachés

[Arranque](../README.md) · [Arquitectura](arquitectura.md) · [Pruebas](contratos-y-pruebas.md)

## Identidad, autorización y entrada

Cada subgrafo autentica con HTTP Basic y Spring Security sin sesión persistente. Apollo Router reenvía `Authorization` a los subgrafos. `@PreAuthorize` protege operaciones administrativas como `createProduct`, `changeOrderStatus` e `InformeDeVentas`. El servicio de pedidos limita la lectura de pedidos, reportes y eventos en función de la identidad y el rol. En WebSocket las credenciales se comprueban en el handshake HTTP. [Configuración Security](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/infraestructura/seguridad/SeguridadGraphQl.java) · [Controlador de Pedidos](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/graphql/OrderGraphQlController.java).

| Propiedad | Valor local |
| --- | --- |
| `referencia.seguridad.usuario` y `referencia.seguridad.clave` | `cliente` y `cliente-local` |
| `referencia.seguridad.admin-usuario` y `referencia.seguridad.admin-clave` | `admin` y `admin-local` |
| `referencia.graphql.profundidad-maxima` | `12` |
| `referencia.graphql.complejidad-maxima` | `400` |
| `referencia.graphql.peticiones-por-minuto` | `120` por usuario y subgrafo |
| `referencia.graphql.bytes-maximos-http` | `65536` |
| `referencia.graphql.solo-documentos-confiables` | `false` |
| `referencia.graphql.documentos-confiables` | `classpath*:trusted/*.graphql` |

La validación pasa por coerción GraphQL y por Jakarta Validation. Por ejemplo, `quantity` de tipo `Int!` comprueba el tipo y la presencia, y `@Positive` comprueba la regla de dominio de la entrada. Spring comprueba `@Valid` también en el input compuesto. El resolutor formatea errores de entrada y permisos sin propagar trazas. Mantén los códigos esperados de negocio en las uniones o payloads del SDL. [Errores GraphQL](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/adaptador/graphql/ErroresGraphQl.java).

La instrumentación de GraphQL Java aplica profundidad y complejidad en la operación que recibe cada subgrafo. El router Core añade límites de tamaño, recursión del parser, tokens y selecciones recursivas sobre el documento del cliente. Las peticiones federadas pueden contar varias veces hacia las cuotas de subgrafo, porque el router puede ejecutar más de un `Fetch`. Redis implementa una ventana de un minuto con un script atómico. El perfil local usa Caffeine. Si Redis deja de estar disponible se rechaza la operación protegida por cuota. [Límites y configuración](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/adaptador/configuracion/PlataformaGraphQlConfiguration.java) · [Cuotas](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/aplicacion/puerto/LimitePeticiones.java).

## Qué reutiliza cada caché

| Caché | Clave y alcance | Contenido |
| --- | --- | --- |
| DataLoader | Identidad durante una operación | Resultados de lotes de categorías, marcas y relaciones. Previene consultas N+1 en esos resolvers. |
| Datos de Catálogo | Claves de caché tipadas, ámbito por aplicación | Datos de producto en Caffeine o Redis según perfil. El gestor coordina la invalidación con la confirmación de la transacción. |
| Documento preparado | Texto del documento y esquema del motor | Análisis y validación que GraphQL Java puede reutilizar. Los permisos, variables y resolvers se procesan por petición. |
| APQ | SHA-256 del texto UTF-8 | Cadena GraphQL registrada para evitar reenviarla. La caché de cada proceso caduca. |
| Plan del router | Operación y versión de supergraph | Secuencia de llamadas a subgrafos que luego se ejecuta con las variables y el contexto actuales. |

[Caché de datos](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/infraestructura/cache/AlmacenamientoGraphQl.java) · [Caché de documentos](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/adaptador/graphql/CacheDocumentosGraphQl.java).

## APQ y documentos confiables

Con APQ normal, el cliente envía `extensions.persistedQuery` con `version: 1` y `sha256Hash`. Si el documento todavía no está en caché, reenvía el mismo hash con el texto exacto en `query`. Las peticiones siguientes pueden enviar sólo el hash. La plataforma valida que el hash coincida con el texto. Usa `Accept: application/json` para observar la negociación clásica de APQ. [Implementación APQ](../servicios/plataforma/src/main/java/com/doctools/graphql/plataforma/aplicacion/documentos/DocumentosPersistidos.java).

El modo confiable habilita sólo los archivos que se cargaron al arrancar. Repite este ejercicio sobre Catálogo directo, iniciado con `--referencia.graphql.solo-documentos-confiables=true`.

```powershell
$archivo = 'servicios/plataforma/src/main/resources/trusted/estado.graphql'
$hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $archivo).Hash.ToLowerInvariant()
$auth = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes('cliente:cliente-local'))
$body = @{ extensions = @{ persistedQuery = @{ version = 1; sha256Hash = $hash } } } |
  ConvertTo-Json -Depth 8
Invoke-RestMethod http://127.0.0.1:8081/graphql -Method Post -ContentType application/json `
  -Headers @{ Authorization = "Basic $auth"; Accept = 'application/json' } -Body $body
```

El archivo de confianza forma parte del classpath. Si lo editas, vuelve a empaquetar para actualizar el contrato y calcula el hash de los nuevos bytes. El texto libre recibe `TRUSTED_DOCUMENT_REQUIRED`, y un hash ausente del manifiesto recibe `TRUSTED_DOCUMENT_UNKNOWN`. [Documento autorizado](../servicios/plataforma/src/main/resources/trusted/estado.graphql).

Para el tráfico federado, aplica la lista de confianza en el punto que recibe el documento original. El planificador reescribe ese documento en consultas internas. Deja desactivado el modo estricto del subgrafo para ese tráfico y protege su acceso de red. El router Core de esta referencia usa APQ. El [fragmento GraphOS](../contratos/federacion/documentos-confiables.graphos.yaml) muestra cómo usar un [manifiesto persistido](https://www.apollographql.com/docs/graphos/platform/security/persisted-queries) con una licencia compatible.
