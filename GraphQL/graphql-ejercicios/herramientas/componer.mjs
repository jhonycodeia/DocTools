import { readdir, readFile, mkdir, writeFile } from 'node:fs/promises';
import { composeServices } from '@apollo/composition';
import { printSchema, Supergraph } from '@apollo/federation-internals';
import { parse } from 'graphql';

// Compone directamente los SDL versionados. Las URL del router se pueden sustituir al arrancar.
const subgrafos = [
  { name: 'catalogo', url: 'http://127.0.0.1:8091/graphql' },
  { name: 'resenas', url: 'http://127.0.0.1:8092/graphql' },
];

for (const subgrafo of subgrafos) {
  const carpeta = new URL(`../servicios/${subgrafo.name}/src/main/resources/graphql/`, import.meta.url);
  const nombres = (await readdir(carpeta)).filter(nombre => nombre.endsWith('.graphqls')).sort();
  const sdl = await Promise.all(nombres.map(nombre => readFile(new URL(nombre, carpeta), 'utf8')));
  subgrafo.typeDefs = parse(sdl.join('\n\n'));
}

const resultado = composeServices(subgrafos);
if (resultado.errors?.length) {
  throw new Error(resultado.errors.map(error => error.toString()).join('\n\n'));
}

const salida = new URL('../target/federacion/', import.meta.url);
await mkdir(salida, { recursive: true });
await writeFile(new URL('supergraph.graphql', salida), resultado.supergraphSdl + '\n');
await writeFile(new URL('api.graphql', salida), printSchema(Supergraph.build(resultado.supergraphSdl).apiSchema()) + '\n');
console.log('Generados target/federacion/api.graphql y target/federacion/supergraph.graphql');
for (const aviso of resultado.hints ?? []) console.log(aviso.toString());
