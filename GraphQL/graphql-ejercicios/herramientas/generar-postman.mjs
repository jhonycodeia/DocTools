import { mkdir, readdir, readFile, writeFile } from 'node:fs/promises';

/** Genera la colección a partir de las mismas recetas que verifica el script de red. */
const carpeta = new URL('../peticiones/', import.meta.url);
const grupos = new Map([
  ['Catálogo', []],
  ['Mutaciones', []],
  ['Reseñas', []],
  ['Router', []],
  ['Suscripción SSE', []],
]);

for (const archivo of (await readdir(carpeta)).filter(nombre => nombre.endsWith('.json')).sort()) {
  const nombre = archivo.replace(/\.json$/, '');
  const id = Number(nombre.slice(0, 2));
  // La suscripción por WebSocket se configura manualmente en Postman.
  if (id === 29) continue;

  const esMutacion = [19, 20, 21, 22, 32].includes(id);
  const grupo = esMutacion ? 'Mutaciones' : id === 24 ? 'Reseñas' : [26, 27].includes(id) ? 'Router'
    : id === 28 ? 'Suscripción SSE' : 'Catálogo';
  const host = grupo === 'Router' ? 'router' : grupo === 'Reseñas' ? 'resenas' : 'catalogo';
  const cuerpo = JSON.parse(await readFile(new URL(archivo, carpeta), 'utf8'));
  const accept = id === 28 ? 'text/event-stream' : id === 16 ? 'application/graphql-response+json' : 'application/json';

  const request = {
    method: 'POST',
    header: [
      { key: 'Content-Type', value: 'application/json' },
      { key: 'Accept', value: accept },
    ],
    url: '{{' + host + '}}/graphql',
    body: { mode: 'raw', raw: JSON.stringify(cuerpo, null, 2), options: { raw: { language: 'json' } } },
  };
  if (id === 15) request.header.push({ key: 'X-Correlacion', value: 'consulta-001' });
  if (esMutacion) request.auth = { type: 'basic', basic: [
    { key: 'username', value: '{{usuario}}', type: 'string' },
    { key: 'password', value: '{{clave}}', type: 'string' },
  ] };
  grupos.get(grupo).push({ name: nombre, request });
}

const coleccion = {
  info: {
    name: 'GraphQL Ejercicios - biblioteca',
    description: 'Colección generada desde peticiones/. Ver docs/peticiones.md para WebSocket, GET, QUERY y APQ.',
    schema: 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
  },
  variable: Object.entries({
    catalogo: 'http://127.0.0.1:8091',
    resenas: 'http://127.0.0.1:8092',
    router: 'http://127.0.0.1:4090',
    usuario: 'admin',
    clave: 'admin-local',
  }).map(([key, value]) => ({ key, value, type: 'string' })),
  item: Array.from(grupos, ([name, item]) => ({ name, item })),
};

const destino = new URL('../target/graphql-ejercicios.postman_collection.json', import.meta.url);
await mkdir(new URL('.', destino), { recursive: true });
await writeFile(destino, JSON.stringify(coleccion, null, 2) + '\n');
console.log('Colección generada en target/graphql-ejercicios.postman_collection.json');
