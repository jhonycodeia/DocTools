# Mockito con JUnit Jupiter

[Volver a la guía](../README.md)

Mockito crea dobles para controlar el entorno de una prueba. **Stubbing** es programar qué hace el doble cuando se invoca un método. **Verificación** es comprobar si el código bajo prueba realizó una llamada. Las aserciones de Jupiter comprueban resultados, excepciones y estado.

## Ejecutar los ejemplos

Ubícate en la carpeta que contiene el `pom.xml`.

```powershell
.\mvnw.cmd '-Dtest=dev.junitguia.mockito.*Test' test
.\mvnw.cmd '-Dtest=AlcancesMockitoTest#simulaUnMetodoEstaticoDuranteElBloque' test
```

```bash
sh ./mvnw '-Dtest=dev.junitguia.mockito.*Test' test
```

| Quiero recordar | Ejemplo ejecutable |
| --- | --- |
| Probar un servicio con dos dependencias y datos reales | [AnotacionesMockitoTest](../src/test/java/dev/junitguia/mockito/AnotacionesMockitoTest.java) |
| Configurar retornos, excepciones, respuestas y métodos `void` | [StubbingMockitoTest](../src/test/java/dev/junitguia/mockito/StubbingMockitoTest.java) |
| Elegir matchers, trabajar con varargs y capturar argumentos | [MatchersYCapturaMockitoTest](../src/test/java/dev/junitguia/mockito/MatchersYCapturaMockitoTest.java) |
| Verificar cantidad, orden, ausencia e interacciones asíncronas | [VerificacionMockitoTest](../src/test/java/dev/junitguia/mockito/VerificacionMockitoTest.java) |
| Simular métodos estáticos, constructores, singletons, records y clases finales | [AlcancesMockitoTest](../src/test/java/dev/junitguia/mockito/AlcancesMockitoTest.java) |
| Inicializar anotaciones y controlar la validación de stubs | [CicloMockitoTest](../src/test/java/dev/junitguia/mockito/CicloMockitoTest.java) |
| Configurar factories, respuestas, serialización, listeners y políticas de mocks | [ConfiguracionMockitoTest](../src/test/java/dev/junitguia/mockito/ConfiguracionMockitoTest.java) |
| Probar la lógica de métodos privados de instancia y estáticos | [MetodosPrivadosTest](../src/test/java/dev/junitguia/mockito/MetodosPrivadosTest.java) |

## Dobles, anotaciones y ciclo de vida

| Herramienta | Uso |
| --- | --- |
| `mock(Tipo.class)` o `mock()` | Crea un doble. Sin stubbing, los resultados dependen del tipo de retorno. Entre los valores predeterminados están cero, `false`, `null`, colecciones vacías y `Optional.empty()`. `mock()` usa inferencia a partir del tipo declarado. |
| `spy(instancia)`, `spy(Tipo.class)` o `spy()` | Crea un doble parcial que usa implementaciones reales. La variante que recibe una instancia usa una copia del estado al construir el spy. Haz las llamadas del escenario a través del spy. |
| `@ExtendWith(MockitoExtension.class)` | Registra la extensión Jupiter de Mockito. Su ciclo inicializa campos, resuelve parámetros y valida stubs. |
| `@MockitoSettings(strictness = Strictness.STRICT_STUBS)` | Registra la extensión mediante una meta-anotación y configura el nivel de validación. `STRICT_STUBS` es el valor predeterminado de la extensión. |
| `@Mock` | Crea mocks en campos y parámetros de constructor o método. Admite `name`, `answer`, `stubOnly`, `extraInterfaces`, `serializable`, `strictness`, `mockMaker` y `withoutAnnotations`. Usa `strictness` en lugar del atributo obsoleto `lenient`. |
| `@Spy` | Inicializa un campo que conserva el comportamiento real. Puedes aportar la instancia, por ejemplo `@Spy List<String> preguntas = new ArrayList<>();`. |
| `@InjectMocks` | Crea o completa el objeto bajo prueba usando mocks y spies declarados. Resuelve los parámetros del constructor por tipo. La inyección por setters o campos también puede usar el nombre entre candidatos del mismo tipo. Si el constructor tiene varios candidatos del mismo tipo, construye el objeto explícitamente para elegir cada dependencia. |
| `@Captor` | Inicializa un `ArgumentCaptor<T>`, incluso cuando `T` es genérico. |
| `@DoNotMock(reason = "...")` | Declara una política sobre un tipo. Mockito informa el motivo si alguien intenta simularlo. |
| `MockitoAnnotations.openMocks(instancia)` | Inicialización manual de campos anotados. Mantén abierto el `AutoCloseable` durante la prueba. |
| `MockitoSession` | API manual para inicializar, configurar la validación y cerrar una sesión. Usa `finishMocking()` en `finally` y una sesión activa por hilo. Cuando la integración conoce un fallo previo puede pasárselo a `finishMocking(Throwable)`. |

Con una prueba parametrizada, declara primero los argumentos que suministra Jupiter y después los parámetros que resuelve la extensión, como `@Mock Repositorio repositorio`. Cada mock de parámetro es independiente de los mocks de campo.

```java
@ExtendWith(MockitoExtension.class)
class ServicioTest {
    @Mock Repositorio repositorio;
    @InjectMocks Servicio servicio;

    @Test
    void consultaUnRegistro() {
        when(repositorio.buscar(1)).thenReturn(Optional.of("informe"));

        assertEquals(Optional.of("informe"), servicio.consultar(1));
        verify(repositorio).buscar(1);
    }
}
```

## Programar respuestas

| Necesidad | API rápida |
| --- | --- |
| Retornar un valor o secuencia | `when(mock.leer()).thenReturn("A", "B")`. Después de la secuencia se repite la última respuesta. |
| Lanzar una excepción | `when(mock.leer()).thenThrow(IllegalStateException.class)` o `doThrow(error).when(mock).guardar(...)`. Una excepción comprobada debe ajustarse a la firma del método. |
| Calcular según la invocación | `thenAnswer(inv -> inv.getArgument(0, String.class).strip())`. `InvocationOnMock` ofrece el mock, método, argumentos y `callRealMethod()`. |
| Responder a partir de un argumento o secuencia | `AdditionalAnswers.returnsFirstArg()`, `returnsSecondArg()`, `returnsLastArg()`, `returnsArgAt(i)`, `returnsElementsOf(coleccion)`. `answer` y `answerVoid` adaptan lambdas con argumentos tipados. |
| Controlar un método `void` | `doNothing()`, `doThrow()`, `doAnswer()` y `doCallRealMethod()`. Encadena estas operaciones para preparar llamadas sucesivas. |
| Preparar un spy sin invocar su implementación durante el stubbing | `doReturn(valor).when(spy).leer()`. La expresión `when(spy.leer())` evalúa `leer()` al preparar la prueba. |
| Activar el método real | `thenCallRealMethod()`, `doCallRealMethod()` o respuesta predeterminada `CALLS_REAL_METHODS`. Para métodos que necesitan estado usa una instancia real en un spy o configura el constructor. |
| Escribir Given/When/Then | `given(mock.leer()).willReturn(valor)`, `willThrow(error).given(mock).escribir()`, `then(mock).should().leer()`. También existen `willAnswer`, `willDoNothing`, `willCallRealMethod` y verificación en orden. |

## Matchers, argumentos y varargs

| Qué buscas | API rápida |
| --- | --- |
| Igualdad, identidad o comparación por campos | `eq(valor)`, `same(instancia)`, `refEq(objeto, "campoIgnorado")`. `refEq` compara campos superficialmente. |
| Nulos y tipos | `any()` acepta `null`. `any(Tipo.class)`, `isA(Tipo.class)` y comodines tipados como `anyString()` requieren un valor del tipo. Para nulos usa `isNull()` o `nullable(Tipo.class)`. Para presencia, `notNull()` o `isNotNull()`. |
| Primitivas, texto y colecciones | `anyInt()`, `anyBoolean()`, `anyLong()` y equivalentes, `startsWith`, `endsWith`, `contains`, `matches`, `anyList`, `anySet`, `anyMap`, `anyCollection`, `anyIterable`. |
| Composición y arreglos | `AdditionalMatchers.and/or/not`, `geq/leq/gt/lt`, `cmpEq`, `find`, `aryEq` y tolerancia decimal con `eq(esperado, delta)`. |
| Regla sobre un objeto | `argThat(condicion)`, una implementación de `ArgumentMatcher<T>` con descripción, o `assertArg(arg -> assertEquals(...))` para aserciones en la verificación. Para tipos primitivos usa `intThat`, `booleanThat` y sus equivalentes. |
| Inspeccionar lo que llegó | `ArgumentCaptor.forClass(Tipo.class)`, `ArgumentCaptor.captor()` o `@Captor`. Usa `capture()` en `verify`, `getValue()` para el último argumento y `getAllValues()` para todos. |
| Varargs completos o por posición | En `enviar(String... valores)`, `enviar(any(String[].class))` acepta el arreglo completo. `enviar(any(String.class))` coincide con un argumento de tipo `String`. `enviar()` comprueba que se llamó sin argumentos. |

Si una misma llamada usa un matcher, expresa los demás parámetros con matchers. Estos se evalúan al declarar stubbing o verificar. Sus valores devueltos son marcadores internos y carecen de utilidad como datos de prueba.

```java
when(repositorio.buscar(eq("ES"), anyInt())).thenReturn("guía");
verify(repositorio).buscar(eq("ES"), intThat(id -> id > 0));
```

## Interacciones y validación de stubs

| Qué compruebas | API rápida |
| --- | --- |
| Número exacto, mínimo o máximo | `verify(mock)` equivale a `verify(mock, times(1))`. También puedes usar `never()`, `atLeast(n)`, `atLeastOnce()`, `atMost(n)`, `atMostOnce()` y `only()`. |
| Secuencia del protocolo | `InOrder orden = inOrder(mockA, mockB)`, seguido de `orden.verify(...)`. `calls(n)` consume las llamadas solicitadas en orden y permite verificar las siguientes por separado. |
| Ninguna llamada y ninguna pendiente | `verifyNoInteractions(mock)` comprueba ausencia de interacciones. `verifyNoMoreInteractions(mock)` comprueba que todas quedaron verificadas. `ignoreStubs(mock)` marca para esta comprobación las llamadas que tenían stubbing. |
| Un resultado asíncrono | `timeout(ms).times(n)` puede terminar en cuanto se satisface la verificación. `after(ms)` permite observar un intervalo para modos como `never()`. El ejemplo espera un `Future` para cerrar el trabajo que inició. |
| Contexto propio en el error | `verify(mock, description("Debe generar el comprobante"))`. |
| Ajustes e invocaciones registradas | `mockingDetails(mock)` expone `isMock`, `isSpy`, `getInvocations`, `getStubbings`, `printInvocations` y `getMockCreationSettings`. |
| Reiniciar historial o doble | `clearInvocations(mock)` borra el historial y conserva stubs. `reset(mock)` borra también stubs. Un mock nuevo por escenario facilita entender su estado. |

`STRICT_STUBS` detecta stubs sin uso y posibles discrepancias entre los argumentos esperados y los reales. También marca como verificadas las invocaciones que consumieron stubs. `WARN` permite ejecutar el escenario y emite diagnósticos. `LENIENT` omite esas validaciones. Para un stub opcional, aplica `lenient().when(...)` al caso específico. Para un doble completo, configura `@Mock(strictness = Mock.Strictness.LENIENT)` o `withSettings().strictness(Strictness.LENIENT)`.

## Estáticos, constructores y privados

| Caso | API y alcance |
| --- | --- |
| Clase de nivel superior o clase anidada `static` | Mockito recibe el tipo con `mock(Exterior.Interior.class)`. El modificador de la clase describe cómo se declara el tipo. Si el método es de instancia, se prepara sobre un mock de instancia. |
| Método público o accesible `static` | `mockStatic(Tipo.class)` da un `MockedStatic<T>` con `when`, `verify`, `verifyNoInteractions`, `verifyNoMoreInteractions`, `clearInvocations` y `reset`. Sirve para métodos estáticos de clases e interfaces. |
| Espía estático | `spyStatic(Tipo.class)` llama implementaciones reales por defecto. Disponible desde Mockito 5.23. |
| Construcción con `new` | `mockConstruction(Tipo.class, (mock, contexto) -> ...)`. El contexto contiene `arguments()`, `constructor()` y `getCount()`. `constructed()` lista los dobles creados. `mockConstructionWithAnswer` configura respuestas predeterminadas por instancia. |
| Singleton o constante de enum existente | `mockSingleton(instancia)` prepara esa instancia. Configura y verifica llamadas con la API habitual sobre la propia instancia dentro del alcance. Disponible desde Mockito 5.22. |
| Tipo final, método final o record | Mocks de instancia con el mock maker inline que Mockito 5 usa por defecto. |
| Método privado | Mockito carece de API para preparar o verificar directamente métodos privados. Comprueba el efecto mediante la API accesible de la clase. Los ejemplos de reflexión de Java invocan el método real y dependen de su firma y accesibilidad. |
| Inicializador de clase `static { ... }` | Desde Mockito 5.24, el agente de arranque aplica `-Dmockito.suppress.clinit=nombre.calificado.Clase`. Los campos inicializados en ese bloque conservan el valor inicial de la JVM. La opción afecta al proceso entero. |

Los controladores `MockedStatic`, `MockedConstruction` y `MockedSingleton` actúan en el hilo que los abre y se liberan con `close()`. Usa `try (...)` para delimitar el alcance. Mockito también admite `@Mock MockedStatic<T>` y `@Mock MockedConstruction<T>` gestionados por su extensión. Los fixtures muestran cómo comprobar la restauración y cómo aislar una llamada hecha desde otro hilo.

```java
try (MockedStatic<Formato> formato = mockStatic(Formato.class)) {
    formato.when(() -> Formato.rotulo("A")).thenReturn("preparado");
    assertEquals("preparado", Formato.rotulo("A"));
    formato.verify(() -> Formato.rotulo("A"));
}
```

En Java 25, Maven arranca las JVM de pruebas con `-javaagent` apuntando al JAR de `mockito-core`. La propiedad `mockito.suppress.clinit` del POM se limita a `InicializadorEstaticoFixture`. Los runners del IDE pueden delegar en Maven para reproducir esta configuración.

## Ajustes avanzados

| Ajuste o API | Aplicación |
| --- | --- |
| `withSettings().name(...)`, `extraInterfaces(...)`, `serializable()` | Agrega un nombre a diagnósticos, contratos extra o serialización. `serializable(SerializableMode.ACROSS_CLASSLOADERS)` cubre el caso especial de transferencia entre classloaders. |
| `withSettings().stubOnly()` | Conserva stubs y evita registrar invocaciones para verificación. Útil cuando solo se le pide una respuesta al doble. |
| `withSettings().useConstructor(...).defaultAnswer(CALLS_REAL_METHODS)` | Ejecuta el constructor al crear un mock parcial. Con `outerInstance(objeto)` se puede suministrar la instancia externa de una clase interna. |
| `RETURNS_SMART_NULLS`, `RETURNS_MOCKS`, `RETURNS_DEEP_STUBS`, `RETURNS_SELF` | Diagnóstico de referencias sin stub, dobles para retornos anidados, cadenas de stubs y APIs fluidas que devuelven su propia instancia, respectivamente. `RETURNS_DEFAULTS` es la configuración normal. Una lambda pasada como `defaultAnswer(...)` permite un comportamiento global propio del mock. |
| `AdditionalAnswers.delegatesTo(instancia)` | Envía llamadas a otro objeto real. El estado consultado pertenece al delegado. |
| `MockMakers.INLINE`, `SUBCLASS`, `PROXY` | Selecciona el generador por mock con `withSettings().mockMaker(...)` o `@Mock(mockMaker = ...)`. Inline instrumenta clases y admite casos finales y estáticos. Subclass genera subclases de tipos extensibles. Proxy trabaja con interfaces. |
| `withoutAnnotations()` y `genericTypeToMock(...)` | Configura cómo el mock maker trata metadatos de anotaciones y cómo se conserva el tipo genérico. |
| `invocationListeners`, `stubbingLookupListeners`, `verificationStartedListeners` | Observan llamadas, búsqueda de stubs y comienzo de una verificación en un mock individual. |
| `framework().addListener(...)`, `removeListener(...)`, `getPlugins()` | APIs para eventos de creación e inspección de plugins. Retira los listeners que agregues al finalizar el escenario. |
| `framework().clearInlineMock(mock)` o `clearInlineMocks()` | Limpieza avanzada del estado de mocks inline para integraciones con el framework. Para un controlador estático o de construcción se utiliza su propio ciclo de cierre. |
| SPI de Mockito | `org.mockito.plugins` expone contratos para integraciones, como `MockMaker`, `DoNotMockEnforcer`, `MemberAccessor`, `MockResolver` y `StackTraceCleanerProvider`. Los plugins globales pueden declararse bajo `mockito-extensions/`. El laboratorio demuestra selección por mock e inspección de plugins. |

## Consultar la API oficial

- [Mockito 5.25.0 y cambios de la versión](https://github.com/mockito/mockito/releases/tag/v5.25.0)
- [Guía de MockitoCore y configuración del agente JVM en Java moderno](https://github.com/mockito/mockito/blob/v5.25.0/mockito-core/src/main/java/org/mockito/Mockito.java)
- [MockitoExtension para Jupiter](https://github.com/mockito/mockito/blob/v5.25.0/mockito-extensions/mockito-junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoExtension.java)
- [ArgumentMatchers](https://github.com/mockito/mockito/blob/v5.25.0/mockito-core/src/main/java/org/mockito/ArgumentMatchers.java) y [AdditionalAnswers](https://github.com/mockito/mockito/blob/v5.25.0/mockito-core/src/main/java/org/mockito/AdditionalAnswers.java)
