# Contratos, generación de código y pruebas

[Arranque](../README.md) · [Ejercicios](ejercicios.md) · [Federación](federacion.md)

## Documentación interactiva de la API

GraphiQL explora el esquema mediante introspección. En la pestaña **Docs** puedes seguir los campos, el tipo de retorno, la obligatoriedad, los argumentos, los enums y las descripciones de cada subgrafo. Usa [Catálogo](http://127.0.0.1:8081/graphiql) y [Pedidos](http://127.0.0.1:8082/graphiql) con los [encabezados de demostración](../README.md#primera-petición-desde-powershell). En el router, el modo `--dev` facilita la inspección del plan y el endpoint permite introspección para herramientas GraphQL. El [SDL público](../contratos/federacion/contrato-publicado.graphql) sirve como referencia sin levantar servicios.

| Contrato | Consumidor |
| --- | --- |
| [Catálogo](../servicios/catalogo/src/main/resources/graphql/catalogo.graphqls) y [Pedidos](../servicios/pedidos/src/main/resources/graphql/pedidos.graphqls) | Cada subgrafo, con descripciones de negocio y directivas propias. |
| `target/federacion/supergraph.graphql` | Apollo Router, con metadatos de composición y rutas. |
| `target/federacion/api.graphql` | Clientes y validadores. Se deriva del supergraph. |
| [Contrato publicado](../contratos/federacion/contrato-publicado.graphql) | Línea base versionada de compatibilidad. |
| [Operaciones de referencia](../contratos/operaciones/publicas) | Ejemplos consumibles por GraphiQL, scripts y cliente generado. |

La composición estable de Federation 2 acepta la declaración explícita de `@oneOf` y conserva la descripción del input, mientras la directiva se aplica en Catálogo. El modo federado valida también en Catálogo cuando el router delega. [Tipos de entrada OneOf y Router](https://www.apollographql.com/blog/introducing-graphos-router-3-0).

## Gobierno y generación

```powershell
npm --prefix herramientas ci
npm --prefix herramientas run verificar
```

La verificación compone los subgrafos, valida las operaciones contra el contrato público, ejecuta GraphQL Inspector y genera documentos TypeScript tipados en `target/cliente/`. GraphQL Code Generator deriva las variables y resultados del SDL y de la selección real de cada documento. El mapeo declara los escalares extendidos y mantiene `JSON` como `unknown` para que el cliente lo valide. Para consumidores JavaScript que necesiten precisión decimal y de enteros grandes, define con el equipo un contrato de transporte que preserve esa precisión. [Configuración de Codegen](../herramientas/codegen.mjs) · [Client preset](https://the-guild.dev/graphql/codegen/plugins/presets/preset-client).

El comando `npm --prefix herramientas run contrato:validar -- ruta/al/contrato-anterior.graphql` permite comparar con el SDL de producción de otra versión. Un cambio `BREAKING` falla la comprobación. Un cambio `DANGEROUS` se informa para evaluar su impacto en el consumidor. Prueba renombrar un campo temporalmente y observa el error. Para retirar un campo, introduce primero su reemplazo y marca el anterior `@deprecated`, actualiza a los consumidores y aprueba el corte antes de actualizar la línea base. `legacyProduct` muestra la fase de transición.

## Qué ejecutar y qué leer

| Nivel | Comando o fuente | Comportamiento cubierto |
| --- | --- | --- |
| Unitaria de Catálogo | [Pruebas](../servicios/catalogo/src/test/java) | Consultas y cursores, coerción y mapas de escalares, reportes, decisiones y errores de mutación. |
| Unitaria de Pedidos | [Pruebas](../servicios/pedidos/src/test/java) | Reintentos, dueño de pedidos, transiciones y eventos, fallback del cotizador. |
| Plataforma | [Pruebas](../servicios/plataforma/src/test/java) | HTTP Basic y roles, Jakarta, APQ, caché de documentos, cuotas y límites. |
| Integración Java | `./mvnw.cmd -B -ntp verify` | Arranque Spring, GraphQL real, H2 y flujos HTTP/WebSocket según la suite. Las pruebas de base funcionan sin Docker. |
| Gobierno del SDL | `npm --prefix herramientas run verificar` | Composición, validación, compatibilidad, TypeScript y manifiesto. |
| Gateway en ejecución | `npm --prefix herramientas run prueba:router -- --plan` | Identidad federada, acceso a datos de ambos subgrafos, APQ y plan del router. |

Los informes de JUnit se escriben en `target/surefire-reports` bajo cada módulo. Para una prueba concreta en PowerShell, usa `'-Dtest=NombreDeLaPrueba' '-Dsurefire.failIfNoSpecifiedTests=false'`, junto con `-pl catalogo -am` o `-pl pedidos -am` si quieres limitar el reactor. Maven inicia Mockito como agente de Java para las simulaciones en JDK 25.
