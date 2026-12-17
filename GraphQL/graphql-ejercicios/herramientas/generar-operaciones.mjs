import { readdir, readFile, writeFile } from 'node:fs/promises';
import { parse, print } from 'graphql';

/** Presenta los documentos JSON como GraphQL legible para copiar en GraphiQL. */
const carpeta = new URL('../peticiones/', import.meta.url);
const lineas = [
  '# Operaciones GraphQL para copiar',
  '',
  'Pega el bloque GraphQL en el editor y el bloque JSON en el panel de variables.',
  'Cuando el documento tenga varias operaciones, selecciona el nombre indicado.',
  'Consulta el destino, las credenciales y la captura en el [índice de ejercicios](ejercicios.md).',
  '',
];
const cerca = String.fromCharCode(96).repeat(3);

for (const archivo of (await readdir(carpeta)).filter(nombre => nombre.endsWith('.json')).sort()) {
  const id = archivo.replace(/\.json$/, '');
  const cuerpo = JSON.parse(await readFile(new URL(archivo, carpeta), 'utf8'));
  const documentado = print(parse(cuerpo.query));
  lineas.push('<a id="' + id + '"></a>', '', '## ' + id, '',
    '[Cuerpo JSON original](../peticiones/' + archivo + ')', '',
    'Operación ' + cuerpo.operationName, '',
    cerca + 'graphql', documentado, cerca, '');
  if (cuerpo.variables) {
    lineas.push('Variables', '', cerca + 'json', JSON.stringify(cuerpo.variables, null, 2), cerca, '');
  }
}

await writeFile(new URL('../docs/operaciones.md', import.meta.url), lineas.join('\n'));
console.log('Generado docs/operaciones.md');
