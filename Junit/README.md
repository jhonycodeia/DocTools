# Guía de pruebas Java

Practica pruebas unitarias con JUnit Jupiter y Mockito, y pruebas de integración con Spring Boot. El módulo Maven incluye ejercicios de dominio y un catálogo de libros con HTTP y persistencia en H2. [Guía práctica e índice de ejemplos](JunitJupiterMockito/README.md) · [Mapa de migración de los ejercicios originales](JunitJupiterMockito/docs/05-ejercicios-migrados.md)

## Inicio rápido

Usa un JDK 25 y ejecuta el Maven Wrapper desde la carpeta que contiene el `pom.xml`. En PowerShell, desde este directorio, ejecuta los siguientes comandos.

```powershell
cd JunitJupiterMockito
.\mvnw.cmd -v
.\mvnw.cmd clean verify
```

`clean verify` compila el proyecto, ejecuta las pruebas unitarias y de integración, y genera los informes. La guía incluye los comandos para Linux y macOS y explica cómo ejecutar una prueba individual. [Cómo preparar y ejecutar el módulo](JunitJupiterMockito/README.md#preparar-y-ejecutar)
