# Herramientas GraphQL

Esta carpeta reúne scripts Node.js y sus dependencias de desarrollo. No contiene frontend y ninguna dependencia npm se incluye en los JAR Java.

| Archivo | Uso |
| --- | --- |
| `componer.mjs` | Compone los esquemas de Catálogo y Pedidos y produce `target/federacion/`. |
| `contrato.mjs` | Valida las operaciones y compara cambios contra el contrato versionado. |
| `manifiesto.mjs` | Produce la lista Apollo de operaciones de confianza. |
| `codegen.mjs` | Genera definiciones TypeScript para clientes GraphQL. |
| `prueba-router.mjs` | Comprueba una consulta federada y la negociación APQ contra un router en ejecución. |
| `package.json` y `package-lock.json` | Fijan comandos y versiones de las herramientas npm. |

Desde la carpeta raíz de la aplicación usa `npm --prefix herramientas ci` para instalar las dependencias y `npm --prefix herramientas run verificar` para componer, validar y generar. Node.js 24 o posterior es necesario sólo para estos comandos.
