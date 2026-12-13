package dev.junitguia.mockito;

/** El archivo separado permite que Mockito distinga el stubbing del código que consume el mock. */
final class ConsultaRepositorioFixture {
    private final CicloMockitoTest.Repositorio repositorio;

    ConsultaRepositorioFixture(CicloMockitoTest.Repositorio repositorio) {
        this.repositorio = repositorio;
    }

    String ejecutar(String clave) {
        return repositorio.leer(clave);
    }
}
