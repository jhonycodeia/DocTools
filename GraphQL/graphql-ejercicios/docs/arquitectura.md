# Arquitectura y árbol

Los dos servicios se compilan en el mismo reactor Maven. Cada uno tiene su propio proceso, esquema, casos de uso y almacenamiento. Un servicio conoce el identificador de los datos que pertenecen al otro. Cada resolutor depende de un caso de uso o de un puerto que expresa una necesidad del consumidor.

```text
graphql-ejercicios/
├── README.md
├── .gitignore
├── .mvn/wrapper/
├── mvnw / mvnw.cmd
├── pom.xml
├── compose.yaml
├── docs/
│   ├── arquitectura.md
│   ├── configuracion.md
│   ├── ejercicios.md
│   ├── operaciones.md
│   ├── peticiones.md
│   ├── federacion.md
│   ├── cobertura.md
│   └── evidencias/
├── federacion/router.yaml
├── herramientas/
│   ├── componer.mjs
│   ├── generar-operaciones.mjs
│   ├── generar-postman.mjs
│   ├── verificar-http.mjs
│   └── package.json / package-lock.json
├── peticiones/*.json
└── servicios/
    ├── catalogo/
    │   └── src/
    │       ├── main/
    │       │   ├── java/.../catalogo/
    │       │   │   ├── dominio/                   Libro, Autor, Genero
    │       │   │   ├── aplicacion/                ConsultarCatalogo, EditarCatalogo
    │       │   │   │   └── puerto/                contratos de entrada a adaptadores salientes
    │       │   │   ├── adaptador/graphql/        consultas, mutaciones, suscripciones, cableado SDL
    │       │   │   └── infraestructura/          datos, eventos, cliente, configuración
    │       │   └── resources/
    │       │       ├── graphql/                   SDL separado por tema
    │       │       ├── db/migration/              Flyway
    │       │       └── application*.yml
    │       └── test/java/.../catalogo/
    └── resenas/
        └── src/
            ├── main/
            │   ├── java/.../resenas/
            │   │   ├── dominio/                 Resena
            │   │   ├── aplicacion/              ConsultarResenas, LecturaResenas
            │   │   ├── adaptador/graphql/       relaciones y representación de Libro
            │   │   └── infraestructura/        datos de muestra y configuración
            │   └── resources/graphql/
            └── test/java/.../resenas/
```

```mermaid
flowchart LR
    cliente[Cliente] --> router[Apollo Router]
    router --> catalogo[Subgrafo Catálogo]
    router --> resenas[Subgrafo Reseñas]
    cliente --> catalogo
    catalogo --> casos[Consultar y editar]
    casos --> puerto[Puertos de lectura y escritura]
    puerto --> pg[(PostgreSQL)]
    puerto --> memoria[(Memoria)]
    catalogo -->|HttpSyncGraphQlClient| resenas
```

| Capa | Trabaja con | Regla práctica |
| --- | --- | --- |
| Dominio | Objetos Java y vocabulario de negocio | Mantén identificadores y cambios de versión en tipos del dominio. |
| Aplicación | Casos de uso y puertos | Depende de interfaces pequeñas. Aplica las decisiones de lectura, conflicto y publicación de cambios aquí. |
| Adaptador de entrada | GraphQL, Bean Validation y Spring Security | Traduce argumentos, selección, permisos y errores al contrato externo. |
| Adaptador de salida | JDBC, GraphQL HTTP y Reactor | Implementa las capacidades pedidas por el caso de uso. |
| Configuración | Spring Boot | Selecciona adaptadores por perfil e inyecta dependencias. |

## SOLID en el código

- **Responsabilidad única.** El cursor se codifica en `ConexionLibros`; el caso de uso calcula cuántos resultados hay y el adaptador de datos ejecuta la búsqueda ordenada.
- **Abierto a extensión.** Un tercer almacenamiento puede implementar `LecturaCatalogo` y `EscrituraCatalogo`. La selección del perfil ocurre en la configuración.
- **Sustitución.** Los adaptadores preservan unicidad de ISBN, orden por ID, límites y comparación de versión. La prueba de PostgreSQL comprueba esas garantías con un servidor real.
- **Segregación.** Un caso que solo lee acepta `LecturaCatalogo`. La publicación de cambios y el cliente de Reseñas se expresan mediante puertos distintos.
- **Inversión.** Los casos de uso reciben sus dependencias en el constructor. Las pruebas del caso de uso pueden ejecutarse sin arrancar la aplicación.

## Cómo trasladar un ejercicio

1. Copia el campo y los tipos del SDL. Usa `extend type Query` o `extend type Mutation` si tu proyecto dispersa el contrato entre varios archivos.
2. Copia el método anotado y revisa que el nombre del campo coincida con el contrato.
3. Decide cómo proveer las dependencias del caso de uso mediante constructor.
4. Ajusta nullability, códigos de error y autorización al contrato de tu servicio.
5. Ejecuta la petición y agrega su expectativa a tu suite de pruebas.

## Decisiones de consistencia

PostgreSQL impone el ISBN único y aplica la actualización condicionada por versión en una sola sentencia. Dos clientes que editen la misma versión reciben un éxito y un conflicto. El alta publica el evento tras guardar. El canal local `directBestEffort` emite a observadores conectados con demanda. Para auditabilidad, replay o varias réplicas, el diseño necesita un outbox persistente y un intermediario. En agregaciones remotas el catálogo usa un plazo corto y convierte la caída de Reseñas en un campo nulo con error. [Cliente GraphQL de Spring](https://docs.spring.io/spring-graphql/reference/client.html).
