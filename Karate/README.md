# Laboratorio de Karate · API de mascotas

Un proyecto para consultar y copiar ejemplos de Karate sobre una API REST real de Spring Boot. La aplicación usa Spring Boot **4.2.0**, Karate **2.0.0**, JUnit 6 y Java **21 o superior**. Las pruebas arrancan Tomcat en un puerto aleatorio y usan datos en memoria.

## Ejecutar

En Windows, desde la carpeta de este proyecto:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

En macOS o Linux:

```bash
sh ./mvnw clean verify
sh ./mvnw spring-boot:run
```

También puedes usar `mvn clean verify` si ya tienes Maven. El wrapper prepara Maven 3.10.3. La primera ejecución necesita acceso al repositorio de Maven. Una vez empaquetada la aplicación, puedes iniciar el JAR con `java -jar target/karate-mascotas-1.0.0-SNAPSHOT.jar`.

Con la aplicación en ejecución, prueba la API desde otra terminal:

```powershell
curl.exe -i -H "Content-Type: application/json" --data-binary "@src/test/resources/datos/request/mascotaRequest.json" http://127.0.0.1:8080/api/mascotas
curl.exe -i "http://127.0.0.1:8080/api/mascotas?especie=GATO"
curl.exe -I http://127.0.0.1:8080/api/mascotas
curl.exe -i -X OPTIONS http://127.0.0.1:8080/api/mascotas
```

## Guías

| Guía | Contenido |
| --- | --- |
| [API y aplicación Spring Boot](docs/README.md) | Contratos, métodos HTTP, validación, ejemplos con curl y mapa de clases Java. |
| [Ejercicios de Karate](docs/karate/README.md) | Qué feature abrir para aprender cada tema y cómo reutilizar peticiones, respuestas y escenarios con `call`. |
| [Referencia de Karate](docs/karate/referencia.md) | DSL, aserciones, variables, configuración, API de JavaScript y extensiones. |
| [Runners y reportes](docs/karate/runners.md) | JUnit 6, Runner paralelo y secuencial, llamadas desde Java, propiedades, filtros y CI. |
| [Apuntes iniciales](info.md) | Material original del proyecto. Consulta las equivalencias en la guía de ejercicios. |

## Dónde buscar código

- `src/main/java/dev/mascotas/crud` contiene el recurso, el controlador y el almacenamiento concurrente.
- `src/main/java/dev/mascotas/errores` centraliza el formato de errores de la API.
- `src/main/java/dev/mascotas/http` contiene los endpoints didácticos para cookies, formularios, multipart y XML.
- `src/test/java/dev/mascotas/karate` contiene runners y puentes Java con Javadoc.
- `src/test/resources/ejercicios` agrupa los features por tema y `soporte` contiene los escenarios que se llaman por nombre.
- `src/test/resources/datos/request` y `datos/response` contienen los cuerpos HTTP de entrada y los resultados esperados.

El [informe de la suite paralela](target/karate-reports/paralelo/karate-summary.html) aparece tras ejecutar Maven. La suite por defecto ejecuta cuatro runners en Surefire. El informe de Karate desglosa los 40 escenarios, las filas dinámicas y los pasos internos de cada llamada. La guía de runners incluye el comando del ejercicio optativo de navegador.

Documentación de base. [Spring Boot 4.2](https://docs.spring.io/spring-boot/4.2/index.html) · [Karate](https://docs.karatelabs.io/) · [Release Karate 2.0.0](https://github.com/karatelabs/karate/releases/tag/v2.0.0)
