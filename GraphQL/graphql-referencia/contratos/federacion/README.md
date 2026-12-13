# Federation y Apollo Router

- `supergraph.yaml` declara la versión fijada de Federation, el SDL y la URL de cada subgrafo.
- `router.yaml` configura Apollo Router para desarrollo local.
- `contrato-publicado.graphql` conserva la versión de referencia para revisar cambios compatibles.
- `documentos-confiables.graphos.yaml` y `suscripciones.graphos.yaml` son fragmentos opcionales para instalaciones GraphOS con las funciones correspondientes.

Desde la raíz de `graphql-referencia/`, genera el supergraph con `npm --prefix herramientas run componer`. El resultado de trabajo aparece en `target/federacion/` y no se mantiene a mano. Para conocer entidades y planes consulta [Federación](../../docs/federacion.md).
