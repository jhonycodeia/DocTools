package dev.junitguia.mockito;

import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.DoNotMock;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.exceptions.base.MockitoException;
import org.mockito.exceptions.misusing.DoNotMockException;
import org.mockito.exceptions.verification.SmartNullPointerException;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.listeners.MethodInvocationReport;
import org.mockito.listeners.MockCreationListener;
import org.mockito.listeners.StubbingLookupEvent;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.RETURNS_SMART_NULLS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.framework;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

@MockitoSettings
class ConfiguracionMockitoTest {
    /** Selecciona una respuesta por defecto para un builder y para una dependencia anidada. */
    @Test
    void configuraRespuestasPorDefectoParaBuildersYObjetosAnidados(@Mock(answer = Answers.RETURNS_MOCKS) Catalogo catalogo) {
        ConstructorSolicitud constructor = mock(ConstructorSolicitud.class, RETURNS_SELF);
        Catalogo diagnostico = mock(Catalogo.class, RETURNS_SMART_NULLS);

        assertSame(constructor, constructor.conNombre("informe").conEdicion(2));
        assertTrue(mockingDetails(catalogo.portada()).isMock());
        var error = assertThrows(SmartNullPointerException.class, () -> diagnostico.portada().codigo());
        assertTrue(error.getMessage().contains("portada"));
    }

    /** Prepara una llamada encadenada que conserva el genérico y verifica la interacción en el mock final. */
    @Test
    void configuraDeepStubsConGenericos() {
        Catalogo catalogo = mock(Catalogo.class, RETURNS_DEEP_STUBS);
        when(catalogo.portada().codigo()).thenReturn("GUIA");

        assertEquals("GUIA", catalogo.portada().codigo());
        verify(catalogo.portada()).codigo();
    }

    /** Usa el tipo inferido para un mock genérico y un spy creado a partir de su tipo declarado. */
    @Test
    void creaMocksYSpiesSinPasarClassExplicitamente() {
        List<String> lista = mock();
        BitacoraLocal bitacora = spy();
        when(lista.get(0)).thenReturn("primero");

        assertEquals("primero", lista.get(0));
        assertEquals("local", bitacora.leer());
        assertTrue(mockingDetails(bitacora).isSpy());
    }

    /** Espía comportamiento concreto de una clase abstracta y toma prestado un método default de interfaz. */
    @Test
    void llamaConstructoresYMetodosConcretosConUnMockParcial() {
        Saludo saludo = mock(Saludo.class, withSettings().useConstructor("Hola").defaultAnswer(CALLS_REAL_METHODS));
        doReturn("Mar").when(saludo).destinatario();
        Portada portada = mock(Portada.class, CALLS_REAL_METHODS);

        assertEquals("Hola Mar", saludo.mensaje());
        assertEquals("📘", portada.icono());
    }

    /** Reutiliza la implementación de un objeto existente y observa los efectos sobre ese mismo objeto. */
    @Test
    void delegaLlamadasAUnaInstanciaReal() {
        ContadorLocal contador = new ContadorLocal();
        Contador delegado = mock(Contador.class, delegatesTo(contador));

        delegado.suma();

        assertEquals(1, contador.valor());
        assertEquals(1, delegado.valor());
        verify(delegado).suma();
    }

    /** Elige PROXY para interfaces, SUBCLASS para clases extensibles e INLINE para un tipo final. */
    @Test
    void seleccionaElMockMakerPorMock(@Mock(mockMaker = MockMakers.PROXY) Portada portada) {
        BitacoraLocal bitacora = mock(BitacoraLocal.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        EtiquetaFinal etiqueta = mock(EtiquetaFinal.class, withSettings().mockMaker(MockMakers.INLINE));
        when(portada.codigo()).thenReturn("proxy");
        when(bitacora.leer()).thenReturn("subclase");
        when(etiqueta.codigo()).thenReturn("inline");

        assertEquals("proxy", portada.codigo());
        assertEquals("subclase", bitacora.leer());
        assertEquals("inline", etiqueta.codigo());
        assertNotNull(framework().getPlugins().getMockMaker(MockMakers.PROXY));
        assertThrows(MockitoException.class,
                () -> mock(EtiquetaFinal.class, withSettings().mockMaker(MockMakers.SUBCLASS)));
    }

    /** Configura interfaces adicionales, un nombre visible y la serialización de un doble de prueba. */
    @Test
    void configuraMetadatosYSerializaUnMock() throws Exception {
        Portada portada = mock(Portada.class, withSettings().name("portada serial")
                .serializable().extraInterfaces(Comparable.class));
        when(portada.codigo()).thenReturn("GUIA");

        assertInstanceOf(Comparable.class, portada);
        assertEquals("portada serial", mockingDetails(portada).getMockCreationSettings().getMockName().toString());
        assertEquals("GUIA", portada.codigo());
        Portada restaurada = assertInstanceOf(Portada.class, restaurar(serializar(portada)));
        assertEquals("GUIA", restaurada.codigo());
    }

    /** Muestra que stubOnly permite respuestas programadas y prescinde del historial para verify. */
    @Test
    void creaUnDobleSoloParaStubbing(@Mock(stubOnly = true) Portada portada) {
        when(portada.codigo()).thenReturn("GUIA");

        assertEquals("GUIA", portada.codigo());
        assertTrue(mockingDetails(portada).getInvocations().isEmpty());
        assertThrows(MockitoException.class, () -> verify(portada).codigo());
    }

    /** Compara la conservación de metadatos de tipo con la opción withoutAnnotations. */
    @Test
    void decideSiConservarAnotacionesEnUnaSubclaseGenerada(
            @Mock(mockMaker = MockMakers.SUBCLASS, withoutAnnotations = true) BitacoraLocal sinMetadatos) {
        BitacoraLocal conMetadatos = mock(BitacoraLocal.class, withSettings().mockMaker(MockMakers.SUBCLASS));

        assertTrue(conMetadatos.getClass().isAnnotationPresent(ComponenteDeEjemplo.class));
        assertFalse(sinMetadatos.getClass().isAnnotationPresent(ComponenteDeEjemplo.class));
    }

    /** Registra eventos del mock y consulta el historial de llamadas, stubs y ajustes de creación. */
    @Test
    void observaLaCreacionInvocacionBusquedaYVerificacionDeUnMock() {
        var creado = new AtomicReference<Object>();
        var verificado = new AtomicReference<Object>();
        var llamadas = new ArrayList<MethodInvocationReport>();
        var busquedas = new ArrayList<StubbingLookupEvent>();
        MockCreationListener creacion = (mock, ajustes) -> creado.set(mock);
        framework().addListener(creacion);
        try {
            Portada portada = mock(Portada.class, withSettings()
                    .invocationListeners(llamadas::add)
                    .stubbingLookupListeners(busquedas::add)
                    .verificationStartedListeners(evento -> verificado.set(evento.getMock())));
            when(portada.codigo()).thenReturn("GUÍA");

            assertEquals("GUÍA", portada.codigo());
            verify(portada).codigo();

            assertSame(portada, creado.get());
            assertSame(portada, verificado.get());
            assertTrue(llamadas.stream().anyMatch(llamada -> "GUÍA".equals(llamada.getReturnedValue())));
            assertTrue(busquedas.stream().anyMatch(busqueda -> busqueda.getStubbingFound() != null));
            var detalle = mockingDetails(portada);
            assertEquals(Portada.class, detalle.getMockCreationSettings().getTypeToMock());
            assertEquals(1, detalle.getInvocations().size());
            assertTrue(detalle.getStubbings().iterator().next().wasUsed());
            assertTrue(detalle.printInvocations().contains("codigo"));
        } finally {
            framework().removeListener(creacion);
        }
    }

    /** Valida la política de @DoNotMock y construye una instancia real del objeto de valor. */
    @Test
    void respetaLaAnotacionDoNotMock() {
        var error = assertThrows(DoNotMockException.class, () -> mock(Clave.class));

        assertTrue(error.getMessage().contains("Usa una clave real"));
        assertEquals("guía", new Clave("guía").valor());
    }

    private static byte[] serializar(Object valor) throws Exception {
        var resultado = new ByteArrayOutputStream();
        try (var salida = new ObjectOutputStream(resultado)) {
            salida.writeObject(valor);
        }
        return resultado.toByteArray();
    }

    private static Object restaurar(byte[] bytes) throws Exception {
        try (var entrada = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return entrada.readObject();
        }
    }

    interface ConstructorSolicitud {
        ConstructorSolicitud conNombre(String nombre);

        ConstructorSolicitud conEdicion(int edicion);
    }

    interface Catalogo extends Repositorio<Portada> {
    }

    interface Repositorio<T> {
        T portada();
    }

    interface Portada {
        String codigo();

        default String icono() {
            return "📘";
        }
    }

    @ComponenteDeEjemplo
    static class BitacoraLocal {
        String leer() {
            return "local";
        }
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @interface ComponenteDeEjemplo {
    }

    abstract static class Saludo {
        private final String prefijo;

        Saludo(String prefijo) {
            this.prefijo = prefijo;
        }

        abstract String destinatario();

        String mensaje() {
            return prefijo + " " + destinatario();
        }
    }

    interface Contador {
        void suma();

        int valor();
    }

    static final class ContadorLocal implements Contador {
        private int valor;

        @Override
        public void suma() {
            valor++;
        }

        @Override
        public int valor() {
            return valor;
        }
    }

    record EtiquetaFinal(String codigo) {
    }

    @DoNotMock(reason = "Usa una clave real")
    record Clave(String valor) {
    }
}
