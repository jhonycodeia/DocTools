import assert from 'node:assert/strict';
import { createHash, randomInt } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';

/** Ejecuta las recetas desde la red real y conserva las respuestas sin sustituir valores. */
const catalogo = process.env.CATALOGO_GRAPHQL_URL ?? 'http://127.0.0.1:8091/graphql';
const resenas = process.env.RESENAS_GRAPHQL_URL ?? 'http://127.0.0.1:8092/graphql';
const router = process.env.ROUTER_GRAPHQL_URL ?? 'http://127.0.0.1:4090/graphql';
const usuario = process.env.GQL_ADMIN_USUARIO ?? 'admin';
const clave = process.env.GQL_ADMIN_CLAVE ?? 'admin-local';
const incluirRouter = process.argv.includes('--router');
const dependenciaCaida = process.argv.includes('--dependencia-caida');
const perfil = process.argv.includes('--postgres') ? 'postgres' : 'memoria';
const resultados = [];

async function receta(id) {
  return JSON.parse(await readFile(new URL('../peticiones/' + id + '.json', import.meta.url), 'utf8'));
}

async function http({ id, cuerpo, url = catalogo, metodo = 'POST', admin = false,
                      accept = 'application/json', cabeceras = {} }) {
  const destino = new URL(url);
  if (metodo === 'GET') {
    for (const [nombre, valor] of Object.entries(cuerpo)) {
      destino.searchParams.set(nombre, typeof valor === 'string' ? valor : JSON.stringify(valor));
    }
  }
  const headers = { Accept: accept, ...cabeceras };
  if (admin) headers.Authorization = 'Basic ' + Buffer.from(usuario + ':' + clave).toString('base64');
  if (metodo !== 'GET') headers['Content-Type'] = 'application/json';
  const respuesta = await fetch(destino, {
    method: metodo,
    headers,
    signal: AbortSignal.timeout(8000),
    body: metodo === 'GET' ? undefined : JSON.stringify(cuerpo),
  });
  const texto = await respuesta.text();
  let datos;
  try {
    datos = JSON.parse(texto);
  } catch {
    datos = texto;
  }
  resultados.push({ id, url: destino.toString(), metodo, admin, accept, cabeceras, cuerpo,
    estado: respuesta.status, tipo: respuesta.headers.get('content-type'),
    correlacion: respuesta.headers.get('x-correlacion'), datos });
  return { estado: respuesta.status, datos };
}

async function caso(id, comprobar, opciones = {}) {
  const retorno = await http({ id, cuerpo: await receta(id), ...opciones });
  try {
    comprobar(retorno.datos, retorno.estado);
  } catch (error) {
    throw new Error(id + ': ' + JSON.stringify(retorno), { cause: error });
  }
  return retorno.datos;
}

function bien(datos, estado) {
  assert.equal(estado, 200);
  assert.equal(datos.errors, undefined);
  assert.ok(datos.data);
}

function errorCon(datos, codigo) {
  assert.equal(datos.errors?.[0]?.extensions?.codigo, codigo);
}

function websocket(url) {
  const socket = new WebSocket(url.replace(/^http/, 'ws'), 'graphql-transport-ws');
  const recibidos = [];
  const alCambiar = new EventTarget();
  socket.addEventListener('message', evento => {
    recibidos.push(JSON.parse(evento.data));
    alCambiar.dispatchEvent(new Event('mensaje'));
  });
  socket.addEventListener('close', () => alCambiar.dispatchEvent(new Event('mensaje')));
  const enviar = mensaje => socket.send(JSON.stringify(mensaje));
  const esperar = predicado => new Promise((resolver, rechazar) => {
    const tiempo = setTimeout(() => {
      alCambiar.removeEventListener('mensaje', buscar);
      rechazar(new Error('Tiempo agotado en WebSocket: ' + JSON.stringify(recibidos)));
    }, 7000);
    function buscar() {
      const hallado = recibidos.find(predicado);
      if (hallado || socket.readyState === WebSocket.CLOSED) {
        clearTimeout(tiempo);
        alCambiar.removeEventListener('mensaje', buscar);
        if (hallado) resolver(hallado);
        else rechazar(new Error('WebSocket cerrado: ' + JSON.stringify(recibidos)));
      }
    }
    alCambiar.addEventListener('mensaje', buscar);
    buscar();
  });
  socket.addEventListener('open', () => enviar({ type: 'connection_init' }), { once: true });
  return { socket, enviar, esperar, recibidos };
}

async function lecturas() {
  await caso('01-inicio', (d, s) => { bien(d, s); assert.equal(d.data.bienvenido, 'Hola, lectora'); });
  await caso('02-variables', d => assert.equal(d.data.libro.publicado, '2025-04-03'));
  await caso('03-alias-fragmentos', d => {
    assert.equal(d.data.primero.sinopsis, 'Contratos y resolvers');
    assert.ok(!Object.hasOwn(d.data.segundo, 'isbn'));
  });
  await caso('04-oneof-isbn', d => assert.equal(d.data.libro.id, 'l-02'));
  await caso('05-oneof-invalido', d => assert.match(d.errors[0].message, /one.of|exactly|one key/i));
  const primera = await caso('06-pagina', d => {
    assert.ok(d.data.libros.pageInfo.endCursor);
    assert.equal(d.data.libros.pageInfo.hasNextPage, true);
  });
  // La receta estática usa un cursor de las semillas. Aquí se usa el recibido.
  const siguiente = await receta('07-siguiente-pagina');
  siguiente.variables.after = primera.data.libros.pageInfo.endCursor;
  await caso('07-siguiente-pagina', d => {
    assert.notEqual(d.data.libros.nodes[0].id, primera.data.libros.edges[0].node.id);
  }, { cuerpo: siguiente });
  await caso('08-filtro', d => assert.ok(d.data.libros.nodes.some(libro => libro.id === 'l-02')));
  await caso('09-interface', d => assert.equal(d.data.nodo.nombre, 'Ada Salas'));
  await caso('10-union', d => assert.equal(d.data.buscarResultado.__typename, 'Libro'));
  await caso('11-directiva-servidor', d => assert.equal(d.data.libro.tituloDestacado, 'GRAPHQL PRÁCTICO'));
  await caso('12-introspeccion', d => {
    assert.ok(d.data.__type.fields.find(campo => campo.name === 'nombre').isDeprecated);
  });
  await caso('12a-escalar-introspeccion', d => assert.match(d.data.__type.specifiedByURL, /rfc3339/));
  await caso('12b-oneof-introspeccion', d => assert.equal(d.data.__type.isOneOf, true));
  await caso('13-batchmapping', d => assert.equal(d.data.libros.nodes.length, 3));
  await caso('14-dataloader-explicito', d => assert.equal(d.data.libros.nodes.length, 3));
  await caso('15-contexto', d => {
    assert.equal(d.data.correlacion, 'consulta-001');
    assert.equal(d.data.normal.origen, 'catalogo');
    assert.equal(d.data.detalle.origen, 'vista-detallada');
  }, { cabeceras: { 'X-Correlacion': 'consulta-001' } });
  await caso('16-campo-invalido', (d, s) => {
    assert.equal(s, 400);
    assert.match(d.errors[0].message, /campoInexistente/);
  }, { accept: 'application/graphql-response+json' });
  await caso('17-seleccionar-operacion', d => assert.equal(d.data.bienvenido, 'Hola, Ada'));
  await caso('18-cursor-invalido', d => errorCon(d, 'ENTRADA_INVALIDA'));
  await caso('30-complejidad', d => assert.match(d.errors[0].message, /complexity/i));
  await caso('31-no-encontrado', d => {
    assert.equal(d.data.ausente, null);
    assert.equal(d.data.presente.sinopsis, null);
    assert.equal(d.errors, undefined);
  });
}

async function distribucion() {
  if (dependenciaCaida) {
    await caso('23-cliente-remoto', d => {
      assert.equal(d.data.libro.totalResenasRemotas, null);
      errorCon(d, 'DEPENDENCIA_NO_DISPONIBLE');
      assert.deepEqual(d.errors[0].path, ['libro', 'totalResenasRemotas']);
    }, { id: '23-cliente-remoto-error-parcial' });
    return;
  }
  await caso('23-cliente-remoto', d => assert.equal(d.data.libro.totalResenasRemotas, 2));
  await caso('24-resenas', d => assert.equal(d.data.contarResenas, 2), { url: resenas });
  await caso('25-entidades', d => assert.equal(d.data._entities[1].id, 'l-02'));
  if (incluirRouter) {
    await caso('26-federacion', d => assert.equal(d.data.libro.resenas[0].estrellas, 5), { url: router });
    await caso('27-federacion-inversa', d => assert.equal(d.data.resena.libro.titulo, 'GraphQL práctico'),
      { url: router });
  }
}

async function transportesHttp() {
  const inicio = await receta('01-inicio');
  for (const metodo of ['GET', 'QUERY']) {
    const respuesta = await http({ id: '33-http-' + metodo.toLowerCase(), metodo, cuerpo: inicio });
    bien(respuesta.datos, respuesta.estado);
  }
  const getMutacion = await http({ id: '34-get-mutacion', metodo: 'GET', cuerpo: await receta('19-alta') });
  assert.equal(getMutacion.estado, 405);
  const queryMutacion = await http({ id: '34-query-mutacion', metodo: 'QUERY', cuerpo: await receta('19-alta') });
  assert.equal(queryMutacion.estado, 422);
}

async function suscripcionSse() {
  const pulso = await http({ id: '28-pulso-sse', cuerpo: await receta('28-pulso'), accept: 'text/event-stream' });
  assert.equal(pulso.estado, 200);
  assert.match(pulso.datos, /"pulso"\s*:\s*3/);
  assert.match(pulso.datos, /event:\s*complete/);
}

async function consultasPersistidas() {
  const consulta = 'query Cache { bienvenido(nombre: "APQ") }';
  const hash = createHash('sha256').update(consulta).digest('hex');
  const persistida = { extensions: { persistedQuery: { version: 1, sha256Hash: hash } } };
  const url = incluirRouter ? router : catalogo;
  // Spring MVC exige un campo query. El marcador de GraphQL Java delega la búsqueda a la caché.
  const soloHash = incluirRouter ? persistida : { query: 'PersistedQueryMarker', ...persistida };
  const intento = await http({ id: '35-apq-por-hash', url, cuerpo: soloHash });
  if (intento.datos.errors) {
    assert.match(intento.datos.errors[0].message, /PersistedQueryNotFound/i);
  } else {
    assert.equal(intento.datos.data.bienvenido, 'Hola, APQ');
  }
  const carga = await http({ id: '36-apq-registrar', url, cuerpo: { query: consulta, ...persistida } });
  assert.equal(carga.datos.data?.bienvenido, 'Hola, APQ');
  const acierto = await http({ id: '37-apq-acierto', url, cuerpo: soloHash });
  assert.equal(acierto.datos.data?.bienvenido, 'Hola, APQ');
  if (!incluirRouter) {
    const invalida = await http({ id: '37-apq-hash-no-coincide', url,
      cuerpo: { ...persistida, query: 'query Otra { versionApi }' } });
    assert.ok(invalida.datos.errors?.length);
  }
}

async function observabilidad() {
  const url = new URL('/actuator/metrics/graphql.request', catalogo).toString();
  const metrica = await http({ id: '38-metrica-graphql-request', url, metodo: 'GET', cuerpo: {} });
  assert.equal(metrica.estado, 200);
  assert.equal(metrica.datos.name, 'graphql.request');
  assert.ok(metrica.datos.measurements.some(medicion => medicion.statistic === 'COUNT' && medicion.value > 0));
}

async function escriturasYWebSocket() {
  await caso('22-fecha-invalida', d => assert.match(d.errors[0].message, /Fecha/), { admin: true });
  await caso('32-validacion-bean', d => errorCon(d, 'ENTRADA_INVALIDA'), { admin: true });
  await caso('19-alta', d => assert.match(d.errors[0].extensions.codigo, /SIN_PERMISO|SIN_AUTENTICACION/),
    { id: '19-alta-sin-credenciales' });
  const registro = await receta('19-alta');
  registro.variables.entrada.isbn = String(randomInt(9_000_000_000_000, 9_999_999_999_999));
  const alta = await caso('19-alta', (d, s) => bien(d, s), { cuerpo: registro, admin: true });
  const nuevo = alta.data.registrarLibro.id;
  await caso('19-alta', d => errorCon(d, 'CONFLICTO'),
    { id: '19-alta-isbn-duplicado', cuerpo: registro, admin: true });

  const pulso = { id: 'pulso', type: 'subscribe', payload: await receta('28-pulso') };
  const eventos = await receta('29-cambio');
  eventos.variables.id = nuevo;
  const seguir = { id: 'cambio', type: 'subscribe', payload: eventos };
  const sesion = websocket(catalogo);
  try {
    await sesion.esperar(frame => frame.type === 'connection_ack');
    sesion.enviar(seguir);
    sesion.enviar(pulso);
    await sesion.esperar(frame => frame.id === 'pulso' && frame.type === 'complete');
    assert.deepEqual(sesion.recibidos.filter(frame => frame.id === 'pulso' && frame.type === 'next')
      .map(frame => frame.payload.data.pulso), [1, 2, 3]);

    const edicion = await receta('20-edicion-conservar');
    edicion.variables.entrada.id = nuevo;
    await caso('20-edicion-conservar', d => {
      assert.equal(d.data.editarLibro.sinopsis, 'Ejercicio de escritura');
      assert.equal(d.data.editarLibro.version, 1);
    }, { admin: true, cuerpo: edicion });
    await sesion.esperar(frame => frame.id === 'cambio' && frame.type === 'next');
    await caso('20-edicion-conservar', d => errorCon(d, 'CONFLICTO'),
      { id: '20-edicion-version-antigua', admin: true, cuerpo: edicion });

    const borrar = await receta('21-edicion-borrar');
    borrar.variables.entrada.id = nuevo;
    await caso('21-edicion-borrar', d => {
      assert.equal(d.data.editarLibro.sinopsis, null);
      assert.equal(d.data.editarLibro.version, 2);
    }, { admin: true, cuerpo: borrar });
    assert.equal(sesion.recibidos.find(frame => frame.id === 'cambio').payload.data.libroCambiado.tipo, 'EDICION');
    sesion.enviar({ id: 'cambio', type: 'complete' });
    resultados.push({ id: '29-websocket', url: catalogo.replace(/^http/, 'ws'), metodo: 'WebSocket',
      cuerpo: [{ type: 'connection_init' }, seguir, pulso, { id: 'cambio', type: 'complete' }],
      datos: sesion.recibidos });
  } finally {
    sesion.socket.close();
  }
}

function bloque(tipo, dato) {
  const delimitador = String.fromCharCode(96).repeat(3);
  return delimitador + tipo + '\n' + dato + '\n' + delimitador + '\n';
}

function informe() {
  const lineas = ['# Evidencia de ejecución GraphQL', '',
    'Captura de Node.js ' + process.version + ' con el perfil ' + perfil + '.',
    'Cada bloque conserva la solicitud enviada y el contenido recibido en la ejecución.',
    'El nombre de usuario para peticiones autenticadas es ' + usuario + '. La clave no se registra.', ''];
  for (const item of resultados) {
    lineas.push('<a id="' + item.id + '"></a>', '', '## ' + item.id, '',
      '**' + item.metodo + '** ' + item.url, '');
    if (item.accept) lineas.push('Accept ' + item.accept + (item.admin ? ' · Basic Auth' : ''), '');
    if (Object.keys(item.cabeceras ?? {}).length) {
      lineas.push(bloque('json', JSON.stringify(item.cabeceras, null, 2)));
    }
    lineas.push('Petición', '', bloque('json', JSON.stringify(item.cuerpo, null, 2)));
    if (item.estado) lineas.push('HTTP ' + item.estado + (item.tipo ? ' · ' + item.tipo : '') + '.', '');
    if (item.correlacion) lineas.push('X-Correlacion ' + item.correlacion, '');
    lineas.push('Respuesta', '',
      typeof item.datos === 'string' ? bloque('text', item.datos) : bloque('json', JSON.stringify(item.datos, null, 2)));
  }
  return lineas.join('\n');
}

const destino = process.argv.includes('--publicar-evidencia')
  ? new URL('../docs/evidencias/http.md', import.meta.url)
  : new URL('../target/evidencia-http.md', import.meta.url);

try {
  if (dependenciaCaida) {
    await distribucion();
  } else {
    const fallos = [];
    for (const verificar of [lecturas, distribucion, transportesHttp, suscripcionSse,
                             consultasPersistidas, escriturasYWebSocket, observabilidad]) {
      try {
        await verificar();
      } catch (error) {
        fallos.push(error);
      }
    }
    if (fallos.length) throw new AggregateError(fallos, 'Fallaron comprobaciones de red');
  }
  await mkdir(new URL('.', destino), { recursive: true });
  await writeFile(destino, informe());
  console.log('Verificadas ' + resultados.length + ' interacciones. ' + destino.pathname);
} catch (error) {
  // Facilita el diagnóstico sin reemplazar una captura publicada que ya se verificó.
  const diagnostico = new URL('../target/evidencia-fallida.md', import.meta.url);
  await mkdir(new URL('.', diagnostico), { recursive: true });
  await writeFile(diagnostico, informe());
  throw error;
}
