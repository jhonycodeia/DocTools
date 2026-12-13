package dev.junitguia.mockito;

/** Tipo de prueba seleccionado por la propiedad mockito.suppress.clinit del proceso de Surefire. */
final class InicializadorEstaticoFixture {
    static String valor;
    static int numero;

    static {
        valor = "inicializado";
        numero = 7;
    }

    private InicializadorEstaticoFixture() {
    }
}
