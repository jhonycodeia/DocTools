# JUnit Jupiter

[Volver a la guía](../README.md)

Jupiter es el motor que reconoce `org.junit.jupiter.api.Test` y el conjunto de APIs para escribir las pruebas. Una prueba unitaria llama a código Java directamente. Puede construir objetos con `new`, invocar métodos estáticos y comprobar resultados con el mismo conjunto de aserciones.

## Una prueba desde cero

```java
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculadoraTest {
    @Test
    void sumaDosImportes() {
        int total = 20 + 5;

        assertEquals(25, total);
    }
}
```

Conserva este orden mental al escribir el test. Primero crea los datos necesarios, después ejecuta la acción principal y luego compara el resultado. En `assertEquals`, entrega el valor esperado antes que el obtenido. Las clases y métodos pueden tener visibilidad de paquete. Un método `@Test` es de instancia, tiene retorno `void` y no puede ser `private` ni `abstract`.

## Aserciones y supuestos

| Quiero comprobar | API de Jupiter | Ejercicio |
| --- | --- | --- |
| Valor, identidad, tipo o nulos | `assertEquals`, `assertNotEquals`, `assertSame`, `assertNotSame`, `assertInstanceOf`, `assertNull`, `assertNotNull` | `comparaValoresYReferencias` |
| Un predicado o un resultado decimal | `assertTrue`, `assertFalse`, `assertEquals(esperado, obtenido, delta)` | `comparaValoresYReferencias` |
| Arrays, iterables y texto | `assertArrayEquals`, `assertIterableEquals`, `assertLinesMatch` | `comparaColeccionesYTextoMultilinea` |
| Varias propiedades independientes | `assertAll` ejecuta las aserciones y agrega sus fallos. `fail` fuerza un fallo con mensaje | `agrupaFallosIndependientes` |
| Excepciones y operaciones válidas | `assertThrows` acepta subtipos, `assertThrowsExactly` exige el tipo exacto, `assertDoesNotThrow` puede devolver el resultado | `verificaExcepcionesYResultados` |
| Condiciones necesarias para ejecutar | `assumeTrue`, `assumeFalse` y `abort` marcan la prueba como abortada. `assumingThat` ejecuta un bloque opcional | `usaSuposiciones` |
| Un límite de duración | `@Timeout`, `assertTimeout`, `assertTimeoutPreemptively` | `aplicaDistintosLimitesDeTiempo` |

[AsercionesTest.java](../src/test/java/dev/junitguia/jupiter/AsercionesTest.java)

```java
var error = assertThrows(NumberFormatException.class, () -> Integer.parseInt("error"));
assertTrue(error.getMessage().contains("error"));

assertAll("pedido",
        () -> assertEquals("libro", pedido.articulo()),
        () -> assertEquals(2, pedido.cantidad()));
```

`assertTimeout` espera el retorno de la acción en el hilo llamador y luego verifica el límite. `assertTimeoutPreemptively` ejecuta la acción en otro hilo e intenta interrumpirla al vencer el plazo. Ese cambio de hilo importa con transacciones de Spring y cualquier dato en `ThreadLocal`. Para un límite de método, `@Timeout(threadMode = SAME_THREAD)` mantiene el hilo de la prueba y usa una interrupción al vencer el plazo.

## Ciclo de vida y estructura

| Anotación o API | Cuándo elegirla |
| --- | --- |
| `@BeforeAll`, `@AfterAll` | Inicio y cierre de recursos de la clase. Los métodos son estáticos en el ciclo predeterminado |
| `@BeforeEach`, `@AfterEach` | Preparación y limpieza por invocación, incluso en pruebas repetidas o parametrizadas |
| `@TestInstance(PER_METHOD)` | Una instancia por prueba. Es el valor predeterminado y facilita el aislamiento de campos mutables |
| `@TestInstance(PER_CLASS)` | Una instancia por clase. Permite callbacks de clase de instancia y exige controlar el estado compartido |
| `@Nested` | Una clase interna no estática conserva su contexto exterior y permite agrupar varios escenarios |
| `@DisplayName`, `@DisplayNameGeneration` | Nombre explícito para un reporte o generador para toda la clase. El nombre explícito tiene prioridad |
| `@IndicativeSentencesGeneration`, `@SentenceFragment` | Combina fragmentos de la clase y del método con un separador configurable |
| `@TestMethodOrder`, `@TestClassOrder`, `@Order` | Orden de métodos o clases anidadas. `@Order` surte efecto con el selector `OrderAnnotation` |
| `@Tag` | Selección por etiqueta desde el IDE, Maven o una suite. Se admite como meta-anotación |
| Interfaz con métodos `default` | Reutiliza un contrato de pruebas en varias implementaciones |
| Superclase de fixture | Comparte preparación común. La preparación exterior precede a la interior y el cierre ocurre al revés |

[CicloDeVidaTest.java](../src/test/java/dev/junitguia/jupiter/CicloDeVidaTest.java)

Una clase Java estática puede ser el objeto probado. Llama a su método desde un test de instancia y comprueba el retorno. Si el método privado contribuye a una operación pública, verifica el resultado que esa operación expone. La guía de Mockito muestra también el alcance de la reflexión y la diferencia con un mock.

## Condiciones de ejecución

| Familia | Anotaciones | Qué evalúa |
| --- | --- | --- |
| Omisión fija | `@Disabled` | Una razón explícita en el resultado |
| Sistema operativo | `@EnabledOnOs`, `@DisabledOnOs` | Sistema operativo y, opcionalmente, arquitectura |
| Java exacto | `@EnabledOnJre`, `@DisabledOnJre` | Valores de `JRE`, por ejemplo `JAVA_25` |
| Rango de Java | `@EnabledForJreRange`, `@DisabledForJreRange` | Límites inclusivos |
| Variable de entorno | `@EnabledIfEnvironmentVariable`, `@DisabledIfEnvironmentVariable` | Nombre de variable y coincidencia con una expresión regular |
| Propiedad JVM | `@EnabledIfSystemProperty`, `@DisabledIfSystemProperty` | Nombre de propiedad y coincidencia con una expresión regular |
| Predicado propio | `@EnabledIf`, `@DisabledIf` | Un método que devuelve un booleano |
| GraalVM | `@EnabledInNativeImage`, `@DisabledInNativeImage` | Ejecución del test en una imagen nativa |

Las condiciones se evalúan antes de ejecutar el cuerpo. Un supuesto incumplido durante el cuerpo produce un aborto. Las anotaciones de variables y propiedades se pueden repetir y Java agrupa internamente sus declaraciones. El ejemplo de imagen nativa queda omitido al ejecutar Maven sobre una JVM.

[CondicionesTest.java](../src/test/java/dev/junitguia/jupiter/CondicionesTest.java)

## Parametrización

| Origen de los datos | API | Uso |
| --- | --- | --- |
| Literales simples | `@ValueSource` | Una columna de cadenas, números, clases o booleanos |
| Entradas límite | `@NullSource`, `@EmptySource`, `@NullAndEmptySource` | Valores ausentes o vacíos para tipos compatibles |
| Enumeración | `@EnumSource` | Selecciona constantes, con filtros por nombre o rango |
| Registros pequeños | `@CsvSource` | Una fila por invocación y una columna por argumento |
| Datos que viven junto al test | `@CsvFileSource` | Archivo CSV de recursos con cabeceras opcionales |
| Objetos y pares de datos | `@MethodSource`, `Arguments.of`, `Arguments.argumentSet`, `Named` | Una factoría estática o de instancia con `PER_CLASS` |
| Colección declarada en un campo | `@FieldSource` | Campo estático o de instancia con `PER_CLASS`. Para un `Stream` o iterador, usa un `Supplier` |
| Proveedor compartido | `@ArgumentsSource`, `ArgumentsProvider` | Encapsula datos con una clase propia. `AnnotationBasedArgumentsProvider` permite parametrizarla con una anotación |
| Conversión a tipos | `@ConvertWith`, `TypedArgumentConverter`, `@JavaTimeConversionPattern` | Converters por argumento cuando la conversión implícita resulta insuficiente |
| Agregación de columnas | `ArgumentsAccessor`, `@AggregateWith`, `ArgumentsAggregator` | Lee columnas por índice o transforma una fila en un objeto |
| Repetir toda la clase | `@ParameterizedClass`, `@Parameter`, `@BeforeParameterizedClassInvocation`, `@AfterParameterizedClassInvocation` | Aplica cada conjunto de datos a varios tests de la clase. Admite campos o constructor |

```java
@ParameterizedTest(name = "[{index}] {0} + {1} = {2}")
@CsvSource({"2, 3, 5", "0, 7, 7"})
void suma(int primero, int segundo, int esperado) {
    assertEquals(esperado, primero + segundo);
}
```

La firma declara primero los argumentos de la fuente, luego agregadores y al final los parámetros resueltos por extensiones, por ejemplo `TestInfo`. Un campo con `@Parameter` indica inyección por campos. El constructor parametrizado corresponde al ciclo `PER_METHOD`. Los callbacks específicos de clase pueden consumir los argumentos de la invocación antes y después de todos sus tests.

`@ParameterizedTest(argumentCountValidation = STRICT)` detecta desajustes en las columnas que, con validación más permisiva, podrían quedar sin usar. Para establecer este comportamiento también en pruebas y clases parametrizadas de todo el proyecto, configura `junit.jupiter.params.argumentCountValidation=strict` en `junit-platform.properties`. Los argumentos `AutoCloseable` se cierran al finalizar la invocación por defecto. Usa `autoCloseArguments = false` si el mismo objeto tiene que sobrevivir a varias invocaciones y tú controlas su cierre.

[ParametrizadasTest.java](../src/test/java/dev/junitguia/jupiter/ParametrizadasTest.java) · [ClaseParametrizadaTest.java](../src/test/java/dev/junitguia/jupiter/ClaseParametrizadaTest.java) · [precios.csv](../src/test/resources/jupiter/precios.csv)

## Pruebas dinámicas, repetidas y plantillas

| API | Cuándo elegirla |
| --- | --- |
| `@RepeatedTest` y `RepetitionInfo` | Ejecuta la misma regla varias veces. `failureThreshold` limita repeticiones tras fallos y es más predecible con `SAME_THREAD` |
| `@TestFactory`, `DynamicTest` y `DynamicContainer` | Construye casos o grupos en tiempo de ejecución. Los callbacks `@BeforeEach` y `@AfterEach` rodean la fábrica, por lo que cada lambda debe preparar su estado si lo necesita |
| `@TestTemplate`, `TestTemplateInvocationContextProvider` | Una extensión aporta el nombre, los datos y otras extensiones que necesita cada invocación |
| `@ClassTemplate`, `ClassTemplateInvocationContextProvider` | Una extensión repite una clase completa con contextos propios. `@ParameterizedClass` es un caso especializado |

[TiposDePruebaTest.java](../src/test/java/dev/junitguia/jupiter/TiposDePruebaTest.java)

## Recursos, reportes y paralelismo

| API | Uso |
| --- | --- |
| `@TempDir` | Inyecta `Path` o `File` en un campo o parámetro de método. `cleanup` permite `ALWAYS`, `ON_SUCCESS` o `NEVER`. Configura `factory` o `deletionStrategy` para personalizar creación o eliminación |
| `@AutoClose` | Cierra un campo al finalizar su ciclo. Puede elegirse un método de cierre con `value` |
| `TestInfo`, `TestReporter` | Lee nombre, método y etiquetas. Publica diagnósticos y, según el listener, adjunta archivos o directorios |
| `@DefaultLocale`, `@DefaultTimeZone` | Fijan idioma o zona predeterminados durante la prueba y restauran el valor previo |
| `@ReadsDefaultLocale`, `@WritesDefaultLocale`, `@ReadsDefaultTimeZone`, `@WritesDefaultTimeZone` | Coordinan accesos al estado que comparten las pruebas paralelas. Una escritura manual exige restaurar sus cambios |
| `@SetSystemProperty`, `@ClearSystemProperty`, `@RestoreSystemProperties` | Fijan o limpian una propiedad de la JVM y la restauran. `@RestoreSystemProperties` también cubre cambios directos del cuerpo |
| `@ReadsSystemProperty`, `@WritesSystemProperty` | Declaran lecturas y escrituras de propiedades para que Jupiter coordine el paralelismo |
| `@Execution(CONCURRENT)`, `@Execution(SAME_THREAD)` | Cambian el modo de ejecución cuando el paralelismo está activado |
| `@ResourceLock`, `ResourceAccessMode.READ`, `READ_WRITE` | Protegen un recurso por nombre con acceso compartido o exclusivo. El nombre debe coincidir entre quienes lo usan |
| `@Isolated` | Ejecuta una clase sin ejecutar simultáneamente otras clases Jupiter del plan |

Activa el paralelismo en una ejecución local con estas propiedades. Los métodos conservan el modo secuencial predeterminado salvo que pidan explícitamente concurrencia.

```powershell
.\mvnw.cmd "-Djunit.jupiter.execution.parallel.enabled=true" "-Djunit.jupiter.execution.parallel.mode.classes.default=concurrent" test
```

[RecursosTest.java](../src/test/java/dev/junitguia/jupiter/RecursosTest.java)

## Extensiones

| Punto de extensión o registro | Tarea |
| --- | --- |
| `@ExtendWith` | Registra clases de extensión de manera declarativa. Puede formar parte de una meta-anotación |
| `@RegisterExtension` | Registra una instancia configurada mediante un campo. Un campo no estático se registra una vez creada la instancia del test |
| `ExecutionCondition` | Evalúa si un contenedor o método puede ejecutarse |
| `TestInstancePostProcessor` | Inicializa la instancia de prueba después de crearla |
| `BeforeEachCallback`, `BeforeAllCallback`, `AfterEachCallback`, `AfterAllCallback` | Ejecutan lógica alrededor del ciclo. Existen también los puntos `BeforeTestExecutionCallback` y `AfterTestExecutionCallback` alrededor del cuerpo |
| `ParameterResolver` | Declara qué parámetros puede resolver y qué valor entregar. Dos resolvers para el mismo parámetro provocan un conflicto |
| `ExtensionContext.Store` | Guarda datos para un contexto dentro de un `Namespace`. Los valores `AutoCloseable` se cierran al cerrar su almacén en condiciones predeterminadas |
| `InvocationInterceptor` | Rodea la invocación. Puede llamar a `proceed()` para ejecutar el cuerpo |
| `TestWatcher` | Observa éxitos, fallos, abortos u omisiones. Las excepciones del watcher se registran como diagnóstico |

Para descubrir extensiones compartidas con `ServiceLoader`, registra la implementación en `META-INF/services/org.junit.jupiter.api.extension.Extension` y habilita `junit.jupiter.extensions.autodetection.enabled`. La documentación de JUnit incluye también las SPI para crear y limpiar instancias de prueba, manejar excepciones, resolver parámetros de clase y registrar contextos de plantillas. [Modelo de extensiones de JUnit 6.1.3](https://docs.junit.org/6.1.3/extensions/index.html).

[ExtensionesTest.java](../src/test/java/dev/junitguia/jupiter/ExtensionesTest.java)
