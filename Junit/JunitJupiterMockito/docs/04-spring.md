# Pruebas con Spring Boot 4 y Spring Framework 7

[Volver a la guía](../README.md)

El catálogo de ejemplo tiene un controlador HTTP, un servicio, un repositorio JPA y un cliente saliente. Cada prueba arranca la parte de Spring que necesita para comprobar su contrato. [Código del catálogo](../src/main/java/dev/junitguia/spring/)

| Si necesitas comprobar… | Usa… | Ejemplo |
| --- | --- | --- |
| Una clase pura y llamadas a sus colaboradores | `@ExtendWith(MockitoExtension.class)` y `@Mock` | [ServicioExamenesTest](../src/test/java/dev/junitguia/dominio/examen/ServicioExamenesTest.java) |
| Selección de beans, configuración y eventos | `@SpringJUnitConfig`, `@TestConfiguration`, `@RecordApplicationEvents` | [ContextoSpringTest](../src/test/java/dev/junitguia/spring/ContextoSpringTest.java) |
| Rutas, códigos de estado, JSON y llamadas al servicio | `@WebMvcTest`, `MockMvc`, `@MockitoBean` | [LibrosControllerTest](../src/test/java/dev/junitguia/spring/LibrosControllerTest.java) |
| Una consulta derivada y persistencia real en H2 | `@DataJpaTest`, `TestEntityManager`, `@Sql` | [LibroRepositorioTest](../src/test/java/dev/junitguia/spring/LibroRepositorioTest.java) |
| Contrato JSON de un DTO | `@JsonTest`, `JacksonTester` | [LibroJsonTest](../src/test/java/dev/junitguia/spring/LibroJsonTest.java) |
| La petición de un cliente y cómo interpreta la respuesta | `@RestClientTest`, `MockRestServiceServer` | [DisponibilidadClienteTest](../src/test/java/dev/junitguia/spring/DisponibilidadClienteTest.java) |
| El recorrido HTTP completo, incluida la base de datos | `@SpringBootTest` con `RANDOM_PORT`, `@AutoConfigureRestTestClient` | [CatalogoHttpIT](../src/test/java/dev/junitguia/spring/CatalogoHttpIT.java) |

## Dobles de Mockito en el contexto

| Anotación | Qué hace |
| --- | --- |
| `@Mock` y `@Spy` | Crean dobles administrados por Mockito dentro de la prueba. |
| `@MockitoBean` | Registra un mock en el contexto Spring y lo inyecta a los componentes que usan ese tipo. `enforceOverride = true` exige que el bean ya exista. |
| `@MockitoSpyBean` | Envuelve un bean existente con un spy. Los métodos siguen ejecutando el código real, salvo cuando preparas otra respuesta. |
| `@TestBean` | Sustituye un bean con una instancia devuelta por un método fábrica estático, como un `Clock.fixed`. |
| `@TestConfiguration` | Declara configuración para pruebas. Puedes seleccionarla con `@ContextConfiguration`, `@SpringJUnitConfig` o `@Import`, según el caso. |

`@WebMvcTest` aplica `SpringExtension` y configura `MockMvc`. Al indicar el controlador, se cargan ese controlador y los componentes MVC pertinentes. El servicio del ejemplo entra al contexto con `@MockitoBean`.

```java
@WebMvcTest(LibrosController.class)
class LibrosControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean CatalogoLibros catalogo;

    @Test
    void devuelve404SiNoExiste() throws Exception {
        when(catalogo.buscar("desconocido")).thenReturn(Optional.empty());
        mvc.perform(get("/libros/{isbn}", "desconocido"))
                .andExpect(status().isNotFound());
    }
}
```

## Propiedades, datos y transacciones

| Herramienta | Cuándo usarla |
| --- | --- |
| `@ActiveProfiles` | Activa perfiles exclusivos de la prueba. |
| `@TestPropertySource` | Declara propiedades de prueba con valores fijos. |
| `@DynamicPropertySource` | Registra propiedades con proveedores, por ejemplo un puerto asignado en la preparación de la prueba. |
| `@TestConstructor(autowireMode = ALL)` | Hace que Spring resuelva los parámetros del constructor de prueba. |
| `@EnabledIf` de Spring | Permite activar un caso mediante una expresión de Spring. `loadContext = true` habilita la consulta de su entorno. |
| `@RecordApplicationEvents` | Permite consultar los eventos publicados durante el caso a través de `ApplicationEvents`. |
| `@Sql` | Precarga filas con sentencias SQL o con un script antes del caso. |

`@DataJpaTest` abre una transacción de prueba y la revierte al terminar. `persistAndFlush` envía el `INSERT` y `clear` limpia la caché de primer nivel antes de comprobar la lectura. Con `RANDOM_PORT`, la petición llega por otro hilo y usa sus propias transacciones. El ejemplo HTTP prepara filas con el repositorio y las borra en `finally`.

## Dependencias y comandos

Spring Boot 4 distribuye los componentes de prueba en módulos. El [POM](../pom.xml) declara los starters web MVC, JPA y cliente REST junto a sus módulos de prueba. Jackson 3 sirve tanto en MVC como en el ejemplo aislado de JSON. `RestTestClient` pertenece a Spring Framework y su autoconfiguración está en el módulo `spring-boot-resttestclient`.

```powershell
.\mvnw.cmd test '-Dtest=LibrosControllerTest,LibroRepositorioTest,LibroJsonTest'
.\mvnw.cmd test '-Dtest=ContextoSpringTest,DisponibilidadClienteTest'
.\mvnw.cmd verify '-Dit.test=CatalogoHttpIT'
```

El ejemplo del cliente intercepta las llamadas HTTP con `MockRestServiceServer`. Así puedes probar URL, verbo, respuesta JSON y errores del proveedor con datos controlados. [Pruebas en Spring Boot](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html) · [TestContext de Spring Framework](https://docs.spring.io/spring-framework/reference/testing/testcontext-framework.html)
