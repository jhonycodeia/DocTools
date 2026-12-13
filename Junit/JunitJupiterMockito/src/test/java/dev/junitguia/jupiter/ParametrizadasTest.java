package dev.junitguia.jupiter;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.ArgumentCountValidationMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.aggregator.AggregateWith;
import org.junit.jupiter.params.aggregator.ArgumentsAccessor;
import org.junit.jupiter.params.aggregator.ArgumentsAggregator;
import org.junit.jupiter.params.converter.ConvertWith;
import org.junit.jupiter.params.converter.JavaTimeConversionPattern;
import org.junit.jupiter.params.converter.TypedArgumentConverter;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ArgumentsProvider;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.support.ParameterDeclarations;
import org.junit.jupiter.api.extension.ParameterContext;

import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParametrizadasTest {

    static final List<Long> CANTIDADES = List.of(10L, 25L, 100L);

    /** ValueSource entrega un argumento literal por invocación. Se permiten varias fuentes. */
    @ParameterizedTest(name = "[{index}] {0} es positivo")
    @ValueSource(ints = {1, 5})
    @ValueSource(ints = {10, Integer.MAX_VALUE})
    void repiteUnaReglaParaDistintosValores(int numero) {
        assertTrue(numero > 0);
    }

    /** NullSource aporta null a un parámetro de referencia. */
    @ParameterizedTest
    @NullSource
    void aceptaUnValorAusente(String texto) {
        assertNull(texto);
    }

    /** EmptySource entrega un vacío del tipo compatible declarado en la firma. */
    @ParameterizedTest
    @EmptySource
    void aceptaUnaColeccionVacia(List<String> elementos) {
        assertTrue(elementos.isEmpty());
    }

    /** NullAndEmptySource combina null y vacío. ValueSource añade variantes de espacios. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void reconoceTextoSinContenido(String texto) {
        assertTrue(texto == null || texto.isBlank());
    }

    /** EnumSource selecciona constantes y puede filtrarlas por nombre, modo o rango. */
    @ParameterizedTest
    @EnumSource(value = Month.class, names = {"APRIL", "JUNE", "SEPTEMBER", "NOVEMBER"})
    void seleccionaMesesDeTreintaDias(Month mes) {
        assertEquals(30, mes.length(false));
    }

    /** FieldSource consume una colección estática para mantener los datos fuera de la anotación. */
    @ParameterizedTest
    @FieldSource("CANTIDADES")
    void aceptaCantidadesDeUnCampo(long cantidad) {
        assertEquals(0L, cantidad % 5);
    }

    /** CsvSource separa columnas, trata comillas y convierte valores al tipo de la firma. */
    @ParameterizedTest(argumentCountValidation = ArgumentCountValidationMode.STRICT)
    @CsvSource(value = {"1; 2; 3", "10; 5; 15", "-1; 1; 0"}, delimiter = ';')
    void verificaSumasPorFila(int primero, int segundo, int esperado) {
        assertEquals(esperado, primero + segundo);
    }

    /** El CSV puede distinguir un literal vacío de null y personalizar valores nulos. */
    @ParameterizedTest
    @CsvSource(value = {"'pan, integral', N/A, ''"}, nullValues = "N/A")
    void interpretaComillasYNulos(String descripcion, String ausente, String vacio) {
        assertEquals("pan, integral", descripcion);
        assertNull(ausente);
        assertTrue(vacio.isEmpty());
    }

    /** CsvFileSource lee un recurso del classpath con cabeceras visibles en cada caso. */
    @ParameterizedTest(name = "{arguments}")
    @CsvFileSource(resources = "/jupiter/precios.csv", useHeadersInDisplayName = true)
    void cargaDatosDeUnArchivoCsv(String articulo, int cantidad, BigDecimal precio, BigDecimal total) {
        assertNotNull(articulo);
        assertEquals(total, precio.multiply(BigDecimal.valueOf(cantidad)));
    }

    /** MethodSource entrega instancias complejas y nombres legibles por conjunto o argumento. */
    @ParameterizedTest(name = "{argumentSetNameOrArgumentsWithNames}")
    @MethodSource("datosDePedido")
    void usaUnaFabricaDeArgumentos(Pedido pedido, BigDecimal total, TestInfo testInfo) {
        assertEquals(total, pedido.precio().multiply(BigDecimal.valueOf(pedido.cantidad())));
        assertNotNull(testInfo.getDisplayName());
    }

    static Stream<Arguments> datosDePedido() {
        var cuaderno = new Pedido("cuaderno", 2, new BigDecimal("5000"));
        var lapiz = new Pedido("lápiz", 3, new BigDecimal("1500"));
        return Stream.of(
                Arguments.argumentSet("dos cuadernos", cuaderno, new BigDecimal("10000")),
                Arguments.of(Named.of("tres lápices", lapiz), new BigDecimal("4500")));
    }

    /** ArgumentsSource reutiliza un proveedor que puede inspeccionar las declaraciones y el contexto. */
    @ParameterizedTest
    @ArgumentsSource(ArticulosValidos.class)
    void obtieneArgumentosDeUnProveedor(String articulo) {
        assertTrue(List.of("libro", "lápiz").contains(articulo));
    }

    static class ArticulosValidos implements ArgumentsProvider {
        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations declaraciones,
                                                             ExtensionContext contexto) {
            return Stream.of("libro", "lápiz").map(Arguments::of);
        }
    }

    /** Una conversión de fecha usa un patrón y otra conversión delega en una clase propia. */
    @ParameterizedTest
    @CsvSource({"25/12/2026,  cop", "01/01/2026, cop"})
    void convierteArgumentos(@JavaTimeConversionPattern("dd/MM/uuuu") LocalDate fecha,
                             @ConvertWith(CodigoMoneda.class) String moneda) {
        assertEquals(2026, fecha.getYear());
        assertEquals("COP", moneda);
    }

    static class CodigoMoneda extends TypedArgumentConverter<String, String> {
        CodigoMoneda() {
            super(String.class, String.class);
        }

        @Override
        protected String convert(String source) {
            return source.strip().toUpperCase(Locale.ROOT);
        }
    }

    /** ArgumentsAccessor recupera columnas por índice y las convierte según el método solicitado. */
    @ParameterizedTest
    @CsvSource("libro, 2, 3500")
    void leeColumnasConUnAccessor(ArgumentsAccessor fila) {
        assertEquals("libro", fila.getString(0));
        assertEquals(7000, fila.getInteger(1) * fila.getInteger(2));
    }

    /** Una meta-anotación de AggregateWith transforma la fila completa en un objeto de dominio. */
    @ParameterizedTest
    @CsvSource({"libro, 2, 3500", "cuaderno, 4, 1750"})
    void agregaColumnasEnUnObjeto(@PedidoDeCsv Pedido pedido) {
        BigDecimal total = pedido.precio().multiply(BigDecimal.valueOf(pedido.cantidad()));
        assertEquals(new BigDecimal("7000"), total);
    }

    @Target(PARAMETER)
    @Retention(RUNTIME)
    @AggregateWith(AgregadorDePedidos.class)
    @interface PedidoDeCsv {
    }

    static class AgregadorDePedidos implements ArgumentsAggregator {
        @Override
        public Pedido aggregateArguments(ArgumentsAccessor fila, ParameterContext contexto) {
            return new Pedido(fila.getString(0), fila.getInteger(1), fila.get(2, BigDecimal.class));
        }
    }

    record Pedido(String articulo, int cantidad, BigDecimal precio) {
    }
}
