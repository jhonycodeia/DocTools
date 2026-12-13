package dev.junitguia.jupiter;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.suite.api.AfterSuite;
import org.junit.platform.suite.api.BeforeSuite;
import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.DisableParentConfigurationParameters;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.IncludeTags;
import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Suite
@SuiteDisplayName("Suite de catálogo de JUnit Platform")
@SelectClasses(FixtureDeCatalogo.class)
@IncludeEngines("junit-jupiter")
@IncludeTags("catalogo")
@DisableParentConfigurationParameters
@ConfigurationParameter(key = "junit.guia.modo-catalogo", value = "suite")
class SuiteDeCatalogoTest {

    static boolean iniciada;

    /** Prepara un recurso de la suite antes de ejecutar sus clases seleccionadas. */
    @BeforeSuite
    static void iniciarSuite() {
        iniciada = true;
    }

    /** Libera un recurso de la suite después de ejecutar sus clases seleccionadas. */
    @AfterSuite
    static void cerrarSuite() {
        iniciada = false;
    }
}

@ExtendWith(FixtureDeCatalogo.ResuelveModo.class)
class FixtureDeCatalogo {

    /** El motor de suite selecciona esta etiqueta y aporta su propio parámetro de configuración. */
    @Test
    @Tag("catalogo")
    void usaElParametroDeLaSuite(ModoCatalogo modo) {
        assertTrue(SuiteDeCatalogoTest.iniciada);
        assertEquals("suite", modo.valor());
    }

    /** El filtro IncludeTags de la suite omite este caso. */
    @Test
    @Tag("otra")
    void representaOtroGrupo() {
        assertEquals("otra", "OTRA".toLowerCase(java.util.Locale.ROOT));
    }

    record ModoCatalogo(String valor) {
    }

    static class ResuelveModo implements ParameterResolver {
        @Override
        public boolean supportsParameter(ParameterContext parametro, ExtensionContext contexto) {
            return parametro.getParameter().getType() == ModoCatalogo.class;
        }

        @Override
        public Object resolveParameter(ParameterContext parametro, ExtensionContext contexto) {
            return new ModoCatalogo(contexto.getConfigurationParameter("junit.guia.modo-catalogo")
                    .orElse("directo"));
        }
    }
}
