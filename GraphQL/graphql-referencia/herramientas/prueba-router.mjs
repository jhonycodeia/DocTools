import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';

const endpoint = process.env.GRAPHQL_URL ?? 'http://127.0.0.1:4000/graphql';
const usuario = process.env.REFERENCIA_SEGURIDAD_USUARIO ?? 'cliente';
const clave = process.env.REFERENCIA_SEGURIDAD_CLAVE ?? 'cliente-local';
const authorization = `Basic ${Buffer.from(`${usuario}:${clave}`).toString('base64')}`;

async function ejecutar(cuerpo, cabeceras = {}) {
  const respuesta = await fetch(endpoint, {
    method: 'POST',
    headers: { 'content-type': 'application/json', accept: 'application/json', authorization, ...cabeceras },
    body: JSON.stringify(cuerpo),
    signal: AbortSignal.timeout(10_000),
  });
  const texto = await respuesta.text();
  assert.ok(respuesta.ok, `HTTP ${respuesta.status}: ${texto}`);
  return JSON.parse(texto);
}

const pedidos = await readFile(new URL('../contratos/operaciones/publicas/pedidos.graphql', import.meta.url), 'utf8');
const resultado = await ejecutar({ query: pedidos, operationName: 'PedidoFederado' });
assert.equal(resultado.errors, undefined, JSON.stringify(resultado.errors));
assert.equal(resultado.data.order.id, 'o-demo');
const [linea] = resultado.data.order.lines;
assert.equal(linea.product.id, linea.productId);
assert.ok(linea.product.name.length > 0);
assert.equal(typeof linea.product.shippingEstimateCents, 'number');
assert.equal(linea.product.warehouseCode, 'BOG-01');

if (process.argv.includes('--plan')) {
  const { extensions } = await ejecutar(
    { query: pedidos, operationName: 'PedidoFederado' },
    { 'apollo-expose-query-plan': 'true' },
  );
  const plan = JSON.stringify(extensions);
  assert.match(plan ?? '', /catalogo/);
  assert.match(plan ?? '', /pedidos/);
  console.log(JSON.stringify(extensions, null, 2));
}

const query = 'query ComprobarAPQ { order(id: "o-demo") { id } }';
const sha256Hash = createHash('sha256').update(query).digest('hex');
const extensions = { persistedQuery: { version: 1, sha256Hash } };
const registro = await ejecutar({ query, extensions });
assert.equal(registro.errors, undefined, JSON.stringify(registro.errors));
const recuperacion = await ejecutar({ extensions });
assert.deepEqual(recuperacion.data, registro.data);
console.log('Router verificado: entidad federada, campos de ambos subgrafos y APQ por SHA-256.');
