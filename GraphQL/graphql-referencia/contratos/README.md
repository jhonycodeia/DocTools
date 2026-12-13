# Contratos GraphQL

```text
contratos/
├── federacion/       subgrafos, router, supergraph y contrato público
└── operaciones/
    ├── publicas/     consultas, mutaciones y suscripciones de ejemplo
    └── variables/    valores JSON para reutilizar las operaciones
```

Los SDL de cada subgrafo se mantienen dentro del servicio que los implementa. `federacion/supergraph.yaml` los reúne durante la composición. No edites el SDL generado en `target`. Ejecuta la composición para volver a producir el contrato público y el supergraph para Apollo Router.

Empieza con [federación](../docs/federacion.md) y [el catálogo de operaciones](../docs/ejercicios.md).
