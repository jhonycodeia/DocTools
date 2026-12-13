import { createHash } from 'node:crypto';
import { mkdir, readdir, readFile, writeFile } from 'node:fs/promises';
import { concatAST, parse, print, separateOperations } from 'graphql';

// El cuerpo canónico incluye sólo la operación y los fragmentos que utiliza.
const origen = new URL('../contratos/operaciones/publicas/', import.meta.url);
const archivos = (await readdir(origen)).filter(nombre => nombre.endsWith('.graphql')).sort();
const documentos = await Promise.all(archivos.map(async nombre => {
  return parse(await readFile(new URL(nombre, origen), 'utf8'));
}));
const operaciones = Object.entries(separateOperations(concatAST(documentos))).map(([name, documento]) => {
  const definicion = documento.definitions.find(nodo => nodo.kind === 'OperationDefinition');
  if (!name) throw new Error('No se puede publicar una operación sin nombre');
  const body = print(documento);
  return { id: createHash('sha256').update(body).digest('hex'), body, name, type: definicion.operation };
});
const manifiesto = { format: 'apollo-persisted-query-manifest', version: 1, operations: operaciones };
const destino = new URL('../target/federacion/', import.meta.url);
await mkdir(destino, { recursive: true });
await writeFile(new URL('operaciones-confiables.json', destino), `${JSON.stringify(manifiesto, null, 2)}\n`);
console.log(`Manifiesto Apollo generado con ${operaciones.length} operaciones.`);
