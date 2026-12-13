/** Configuración del cliente TypeScript generada desde el contrato público federado. */
export default {
  schema: '../target/federacion/api.graphql',
  documents: '../contratos/operaciones/publicas/*.graphql',
  generates: {
    '../target/cliente/': {
      preset: 'client',
      config: {
        strictScalars: true,
        useTypeImports: true,
        scalars: {
          Date: 'string',
          DateTime: 'string',
          Decimal: 'number',
          Long: 'number',
          JSON: 'unknown',
          UUID: 'string',
          URL: 'string',
        },
      },
    },
  },
};
