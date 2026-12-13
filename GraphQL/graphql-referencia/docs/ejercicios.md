# Índice de ejercicios

[Guía desde cero](../../README.md#graphql-en-breve) · [Arranque](../README.md) · [Pruebas y gobierno](contratos-y-pruebas.md)

## Catálogo

| Resultado | Operación o acción | Implementación |
| --- | --- | --- |
| Coerción escalar, valor predeterminado, matrices, listas y `null` | `TiposDeDatos` con [variables de escalares](../contratos/operaciones/variables/escalares.json) | [EjercicioEscalaresCatalogo](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/aplicacion/tipos/EjercicioEscalaresCatalogo.java) |
| Alias, fragmentos, directivas, relaciones y varios niveles | `CatalogoProfundo`, `BuscarEnCatalogo`, `catalogNode` | [Consulta](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/aplicacion/consulta/EjercicioConsultaCatalogo.java) · [Resolvers de relaciones por lote](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/adaptador/graphql/RelacionesCatalogoController.java) |
| Consulta por criterio exclusivo, filtros combinados y paginación | `product`, `PaginaDeProductos` | [Cursor](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/aplicacion/consulta/ProductCursor.java) · [Adaptador JDBC](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/infraestructura/jdbc/JdbcCatalogStore.java) |
| `JOIN`, `GROUP BY`, `HAVING`, ranking y subconsulta de promedio | `InformeDeInventario` | [Servicio de reportes](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/aplicacion/reporte/EjercicioReportesCatalogo.java) · [SQL del reporte](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/infraestructura/jdbc/JdbcCatalogReportStore.java) |
| Alta, parche de tres estados, resultado de unión, carrera y lote atómico | `CrearProducto`, `EditarProducto`, `AjustarInventario`, `DosAjustesEnSerie`, `ImportarProductos` | [Servicio transaccional](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/aplicacion/mutacion/EjercicioMutacionesCatalogo.java) · [Entrada GraphQL](../servicios/catalogo/src/main/java/com/doctools/graphql/catalogo/adaptador/graphql/MutacionesCatalogoController.java) |

Abre los documentos [consultas de Catálogo](../contratos/operaciones/publicas/catalogo.graphql) y [mutaciones de Catálogo](../contratos/operaciones/publicas/mutaciones-catalogo.graphql). Para reproducir el cursor, conserva `endCursor` y repite con el mismo filtro y orden. Para explorar la jerarquía desde un dato de prueba usa `c-home → c-accessories → c-peripherals → c-mechanical`. Busca `escritorio` para recibir miembros de la unión de catálogo. En las operaciones administrativas envía las credenciales de `admin`.

Para practicar el parche, crea primero un producto con las [variables de alta](../contratos/operaciones/variables/crear-producto.json). Guarda `id` y `version`. Envía `{"description":null}` en `parche` para borrar y `{}` para dejar la descripción como está. Reutiliza la versión anterior para observar el conflicto. Un lote de importación envía `{"input":{"products":[...]}}` con la misma estructura del alta repetida.

## Pedidos y supergraph

| Resultado | Operación o acción | Implementación |
| --- | --- | --- |
| Listar por propietario, estado, rango y orden | `PedidosFiltrados` | [OrderQueryService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/OrderQueryService.java) |
| Agregar las ventas y ordenar por posición | `InformeDeVentas` con `admin` | [SQL de pedidos](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/infraestructura/JdbcPedidosStore.java) |
| Escribir con input compuesto y recuperar el resultado de reintentos | `Comprar` y la misma clave idempotente dos veces | [CheckoutService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/CheckoutService.java) |
| Cambiar estado y detectar escrituras concurrentes | `CambiarEstado` con `expectedVersion` leída | [OrderStatusService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/OrderStatusService.java) |
| Reproducir y seguir eventos vivos | `EventosDePedidos`, `EstadoDePedido` | [OrderEventService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/OrderEventService.java) |
| Resolver entidades, requisitos y provisión de datos | `PedidoFederado`, `TarifaPorPeso` | [Resolver de entidad Product](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/graphql/FederatedProductController.java) · [Plan](federacion.md#leer-un-plan-real) |
| Aislar un proveedor HTTP degradado | `TarifaPorPeso` con una URL de proveedor de prueba | [ShippingQuoteService](../servicios/pedidos/src/main/java/com/doctools/graphql/pedidos/aplicacion/ShippingQuoteService.java) |

Usa [consultas](../contratos/operaciones/publicas/pedidos.graphql), [mutaciones](../contratos/operaciones/publicas/mutaciones-pedidos.graphql), [suscripciones](../contratos/operaciones/publicas/suscripciones.graphql) y [variables de compra](../contratos/operaciones/variables/compra.json). El resultado de negocio puede ser una rama `OrderError`, por ejemplo `IDEMPOTENCY_CONFLICT` o `VERSION_CONFLICT`. Errores de autorización o coerción pertenecen a la respuesta GraphQL o al transporte HTTP, según dónde se originan.
