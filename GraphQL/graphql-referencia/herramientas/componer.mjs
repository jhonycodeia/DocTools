import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { composeServices } from '@apollo/composition';
import { printSchema, Supergraph } from '@apollo/federation-internals';
import { parse } from 'graphql';
import { parse as parseYaml } from 'yaml';

// La misma configuración sirve para Rover y para componer localmente con npm.
const configuracion = new URL('../contratos/federacion/supergraph.yaml', import.meta.url);
const { subgraphs } = parseYaml(await readFile(configuracion, 'utf8'));
const servicios = await Promise.all(Object.entries(subgraphs).map(async ([nombre, subgrafo]) => {
  const archivo = new URL(subgrafo.schema.file, configuracion);
  const sdl = await readFile(archivo, 'utf8');
  return { name: nombre, url: subgrafo.routing_url, typeDefs: parse(sdl) };
}));

const resultado = composeServices(servicios);
if (resultado.errors?.length) {
  console.error(resultado.errors.map(error => error.toString()).join('\n\n'));
  process.exitCode = 1;
} else {
  const carpeta = new URL('../target/federacion/', import.meta.url);
  await mkdir(carpeta, { recursive: true });
  const api = Supergraph.build(resultado.supergraphSdl).apiSchema();
  await writeFile(new URL('supergraph.graphql', carpeta), `${resultado.supergraphSdl.trimEnd()}\n`);
  await writeFile(new URL('api.graphql', carpeta), `${printSchema(api).trimEnd()}\n`);
  console.log('Supergraph para el router y contrato público generados en target/federacion/.');
  for (const aviso of resultado.hints ?? []) console.log(aviso.toString());
}
