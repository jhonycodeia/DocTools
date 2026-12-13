package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedSingleton;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockConstructionWithAnswer;
import static org.mockito.Mockito.mockSingleton;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spyStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlcancesMockitoTest {
    /** Intercepta, verifica y restaura un método estático de una clase anidada. */
    @Test
    void simulaUnMetodoEstaticoDuranteElBloque() {
        assertEquals("real: A", Formato.rotulo("A"));

        try (MockedStatic<Formato> formato = mockStatic(Formato.class)) {
            formato.when(() -> Formato.rotulo("A")).thenReturn("preparado");

            assertEquals("preparado", Formato.rotulo("A"));
            assertNull(Formato.rotulo("B"));
            formato.verify(() -> Formato.rotulo("A"));
            formato.verify(() -> Formato.rotulo("B"));
            formato.verifyNoMoreInteractions();
        }

        assertEquals("real: A", Formato.rotulo("A"));
    }

    /** Intercepta un método estático de una interfaz mediante un controlador administrado por la extensión. */
    @Test
    void simulaUnMetodoEstaticoDeInterfazConMockAnotado(@Mock MockedStatic<Codigo> codigo) {
        codigo.when(() -> Codigo.normalizar(" raíz ")).thenReturn("R-1");

        assertEquals("R-1", Codigo.normalizar(" raíz "));
        codigo.verify(() -> Codigo.normalizar(" raíz "));
    }

    /** Usa spyStatic para preservar el comportamiento real de los métodos sin stubbing. */
    @Test
    void espiaMetodosEstaticosYPreparaSoloUnaLlamada() {
        try (MockedStatic<Formato> formato = spyStatic(Formato.class)) {
            formato.when(() -> Formato.rotulo("A")).thenReturn("preparado");

            assertEquals("preparado", Formato.rotulo("A"));
            assertEquals("real: B", Formato.rotulo("B"));
            formato.verify(() -> Formato.rotulo("B"));
        }

        assertEquals("real: A", Formato.rotulo("A"));
    }

    /** Ejecuta el mismo método en un hilo virtual y demuestra el alcance local del mock estático. */
    @Test
    void mantieneAisladoUnMockEstaticoEntreHilos() throws Exception {
        try (MockedStatic<Formato> formato = mockStatic(Formato.class);
             var trabajador = Executors.newVirtualThreadPerTaskExecutor()) {
            formato.when(() -> Formato.rotulo("A")).thenReturn("simulado");

            assertEquals("real: A", trabajador.submit(() -> Formato.rotulo("A")).get(5, TimeUnit.SECONDS));
            assertEquals("simulado", Formato.rotulo("A"));
        }
    }

    /** Intercepta los new de un cliente, lee los argumentos del constructor y accede a los mocks creados. */
    @Test
    void inspeccionaLaConstruccionDeUnaDependencia() {
        var constructores = new ArrayList<List<?>>();
        var numeros = new ArrayList<Integer>();
        try (MockedConstruction<ClienteLegado> clientes = mockConstruction(ClienteLegado.class, (mock, contexto) -> {
            constructores.add(List.copyOf(contexto.arguments()));
            numeros.add(contexto.getCount());
            when(mock.ping()).thenReturn("simulado-" + contexto.arguments().getFirst());
        })) {
            var primero = new ClienteLegado("A");
            var segundo = new ClienteLegado("B");

            assertEquals("simulado-A", primero.ping());
            assertEquals("simulado-B", segundo.ping());
            assertEquals(List.of(primero, segundo), clientes.constructed());
            assertEquals(List.of(List.of("A"), List.of("B")), constructores);
            assertEquals(List.of(1, 2), numeros);
            verify(primero).ping();
        }

        assertEquals("real-A", new ClienteLegado("A").ping());
    }

    /** Asigna una respuesta predeterminada al primer objeto construido y otra a los siguientes. */
    @Test
    void programaRespuestasPredeterminadasAlConstruir() {
        try (MockedConstruction<ClienteLegado> clientes = mockConstructionWithAnswer(ClienteLegado.class,
                invocacion -> "primero", invocacion -> "siguientes")) {
            assertEquals("primero", new ClienteLegado("A").ping());
            assertEquals("siguientes", new ClienteLegado("B").ping());
            assertEquals("siguientes", new ClienteLegado("C").ping());
            assertEquals(3, clientes.constructed().size());
        }
    }

    /** Usa un controlador de construcción como parámetro y prepara la instancia fabricada en la prueba. */
    @Test
    void creaUnMockDeConstruccionConMockAnotado(@Mock MockedConstruction<ClienteLegado> clientes) {
        var cliente = new ClienteLegado("A");
        when(cliente.ping()).thenReturn("simulado");

        assertEquals("simulado", cliente.ping());
        assertSame(cliente, clientes.constructed().getFirst());
    }

    /** Simula temporalmente una constante de enum específica y conserva el comportamiento de las demás. */
    @Test
    void alteraLaInstanciaExistenteDeUnSingleton() {
        try (MockedSingleton<Modo> modo = mockSingleton(Modo.NORMAL)) {
            when(Modo.NORMAL.nombre()).thenReturn("simulado");

            assertSame(Modo.NORMAL, modo.getInstance());
            assertEquals("simulado", Modo.NORMAL.nombre());
            assertEquals("rápido", Modo.RAPIDO.nombre());
            verify(Modo.NORMAL).nombre();
        }

        assertEquals("normal", Modo.NORMAL.nombre());
    }

    /** Prueba el soporte de tipos finales, records y métodos finales con el mock maker inline. */
    @Test
    void simulaTiposFinalesRecordsYMetodosFinales() {
        ClienteLegado cliente = mock(ClienteLegado.class);
        Dato dato = mock(Dato.class);
        Protocolo protocolo = mock(Protocolo.class);
        when(cliente.ping()).thenReturn("mock final");
        when(dato.clave()).thenReturn("record");
        when(protocolo.revision()).thenReturn("2");

        assertEquals("mock final", cliente.ping());
        assertEquals("record", dato.clave());
        assertEquals("2", protocolo.revision());
    }

    /** Contrasta mockStatic con la supresión del inicializador configurada al arrancar el agente de Mockito. */
    @Test
    void suprimeUnInicializadorEstaticoSeleccionadoPorLaJvmDePruebas() {
        assertEquals("real", InicializadorDeControl.valor);
        assertNull(InicializadorEstaticoFixture.valor);
        assertEquals(0, InicializadorEstaticoFixture.numero);
    }

    static final class Formato {
        static String rotulo(String id) {
            return "real: " + id;
        }
    }

    interface Codigo {
        static String normalizar(String texto) {
            return texto.strip().toUpperCase(Locale.ROOT);
        }
    }

    static final class ClienteLegado {
        private final String servidor;

        ClienteLegado(String servidor) {
            this.servidor = servidor;
        }

        String ping() {
            return "real-" + servidor;
        }
    }

    enum Modo {
        NORMAL("normal"),
        RAPIDO("rápido");

        private final String nombre;

        Modo(String nombre) {
            this.nombre = nombre;
        }

        String nombre() {
            return nombre;
        }
    }

    record Dato(String clave) {
    }

    static class Protocolo {
        final String revision() {
            return "1";
        }
    }

    static final class InicializadorDeControl {
        static String valor = "real";
    }
}
