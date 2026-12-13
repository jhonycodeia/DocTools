import { readdir, readFile } from 'node:fs/promises';
import { diff } from '@graphql-inspector/core';
import { buildSchema, concatAST, parse, validate } from 'graphql';

// Opera sobre el contrato que verá el cliente. La composición ya comprobó Federation.
const api = new URL('../target/federacion/api.graphql', import.meta.url);
const esquema = buildSchema(await readFile(api, 'utf8'));
const directorio = new URL('../contratos/operaciones/publicas/', import.meta.url);
const archivos = (await readdir(directorio)).filter(nombre => nombre.endsWith('.graphql')).sort();
if (archivos.length === 0) throw new Error('Faltan operaciones públicas para validar');

const documentos = await Promise.all(archivos.map(async nombre => {
  return parse(await readFile(new URL(nombre, directorio), 'utf8'));
}));
const documento = concatAST(documentos);
const errores = validate(esquema, documento);
for (const definicion of documento.definitions) {
  if (definicion.kind === 'OperationDefinition' && !definicion.name) {
    errores.push(new Error('Todas las operaciones de referencia deben tener nombre'));
  }
}
if (errores.length > 0) {
  console.error(errores.map(error => error.toString()).join('\n\n'));
  process.exitCode = 1;
}

const rutaBase = process.argv[2] ?? new URL('../contratos/federacion/contrato-publicado.graphql', import.meta.url);
const anterior = buildSchema(await readFile(rutaBase, 'utf8'));
const cambios = await diff(anterior, esquema);
for (const cambio of cambios) {
  console.log(`${cambio.criticality.level} ${cambio.message}`);
  if (cambio.criticality.level === 'BREAKING') process.exitCode = 1;
}
if (!process.exitCode) console.log(`${archivos.length} documentos válidos y contrato público compatible.`);
