# Servicio Plataforma

Biblioteca común que Catálogo y Pedidos importan para aplicar las mismas políticas GraphQL. Este módulo no expone un subgrafo adicional; configura capacidades que cada subgrafo usa localmente.

## Mapa de paquetes

| Capa | Responsabilidad | Código de entrada |
| --- | --- | --- |
| `adaptador/configuracion` | Ensambla beans, Federation JVM, escalares e instrumentaciones GraphQL. | [PlataformaGraphQlConfiguration.java](src/main/java/com/doctools/graphql/plataforma/adaptador/configuracion/PlataformaGraphQlConfiguration.java) |
| `adaptador/graphql` | Intercepta operaciones, normaliza errores y reutiliza documentos parseados. | [InterceptorOperacionGraphQl.java](src/main/java/com/doctools/graphql/plataforma/adaptador/graphql/InterceptorOperacionGraphQl.java) |
| `adaptador/http` | Adapta el POST de documentos persistidos al transporte HTTP de Spring. | [DocumentoPersistidoHttpFilter.java](src/main/java/com/doctools/graphql/plataforma/adaptador/http/DocumentoPersistidoHttpFilter.java) |
| `aplicacion/documentos` | Resuelve APQ, valida hashes y aplica la política de documentos aprobados. | [DocumentosPersistidos.java](src/main/java/com/doctools/graphql/plataforma/aplicacion/documentos/DocumentosPersistidos.java) |
| `aplicacion/puerto` | Define los contratos de cuota y almacenamiento APQ requeridos por la aplicación. | [Puertos](src/main/java/com/doctools/graphql/plataforma/aplicacion/puerto/README.md) |
| `infraestructura/configuracion` | Valida propiedades externas y carga manifiestos SDL desde recursos. | [PoliticaGraphQl.java](src/main/java/com/doctools/graphql/plataforma/infraestructura/configuracion/PoliticaGraphQl.java) |
| `infraestructura/seguridad` | Configura autenticación HTTP stateless y el filtro de documentos persistidos. | [SeguridadGraphQl.java](src/main/java/com/doctools/graphql/plataforma/infraestructura/seguridad/SeguridadGraphQl.java) |
| `infraestructura/cache` | Implementa almacenamiento de datos local/Redis y declara sus tipos serializados. | [AlmacenamientoGraphQl.java](src/main/java/com/doctools/graphql/plataforma/infraestructura/cache/AlmacenamientoGraphQl.java) |
| `infraestructura/limite` | Implementa el puerto de cuota mediante Caffeine o Redis/Lua y selecciona el adaptador por perfil. | [LimitesPeticionesConfiguration.java](src/main/java/com/doctools/graphql/plataforma/infraestructura/limite/LimitesPeticionesConfiguration.java) |

La dirección de las dependencias queda así: `adaptador → aplicación ← infraestructura`. La aplicación define el puerto y la regla APQ; las implementaciones técnicas viven en infraestructura. `adaptador/configuracion` compone ambas capas para el proceso Spring.

## Pruebas

Las pruebas unitarias cubren los hashes APQ, documentos confiables, caché parseada y límites local/Redis simulado. `PlataformaHttpTest` levanta un servidor real para comprobar Basic Auth, autorización, validación, APQ, profundidad, complejidad, límite del cuerpo y WebSocket.

Desde la raíz `graphql-referencia`, ejecuta el reactor completo con `.\mvnw.cmd -B -ntp clean verify`.

## Más contexto

- [Seguridad, cuotas y cachés](../../docs/seguridad.md)
- [Arquitectura del comercio](../../docs/arquitectura.md)
- [Contratos y pruebas](../../docs/contratos-y-pruebas.md)
