package com.doctools.graphql.plataforma.aplicacion.documentos;

import com.doctools.graphql.plataforma.aplicacion.documentos.DocumentosPersistidos;
import com.doctools.graphql.plataforma.aplicacion.puerto.DocumentosAprendidos;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Prueba la máquina de estados de APQ, su lista de confianza y ambos adaptadores de frecuencia. */
class DocumentosPersistidosTest {
    private static final String CONSULTA = "query Consultar { __typename }";
    private static final String HASH = DocumentosPersistidos.sha256(CONSULTA);

    @Test
    void apqSoloAprendeUnDocumentoConHashVerificado() {
        var registro = registro(false, Map.of());
        var extension = extension(HASH);
        assertThatThrownBy(() -> registro.resolver("", extension))
                .isInstanceOfSatisfying(DocumentosPersistidos.SolicitudRechazada.class,
                        rechazo -> assertThat(rechazo.codigo()).isEqualTo("PERSISTED_QUERY_NOT_FOUND"));
        assertThatThrownBy(() -> registro.resolver(CONSULTA + " ", extension))
                .isInstanceOfSatisfying(DocumentosPersistidos.SolicitudRechazada.class,
                        rechazo -> assertThat(rechazo.codigo()).isEqualTo("PERSISTED_QUERY_HASH_MISMATCH"));

        registro.registrar(registro.resolver(CONSULTA, extension));

        assertThat(registro.resolver("", extension).texto()).isEqualTo(CONSULTA);
    }

    @Test
    void modoConfiableSoloAceptaHashesDelDespliegue() {
        var registro = registro(true, Map.of(HASH, CONSULTA));

        assertThat(registro.resolver("", extension(HASH)).texto()).isEqualTo(CONSULTA);
        assertThatThrownBy(() -> registro.resolver(CONSULTA, extension(HASH)))
                .isInstanceOfSatisfying(DocumentosPersistidos.SolicitudRechazada.class,
                        rechazo -> assertThat(rechazo.codigo()).isEqualTo("TRUSTED_DOCUMENT_REQUIRED"));
        assertThatThrownBy(() -> registro.resolver("", extension("0".repeat(64))))
                .isInstanceOfSatisfying(DocumentosPersistidos.SolicitudRechazada.class,
                        rechazo -> assertThat(rechazo.codigo()).isEqualTo("TRUSTED_DOCUMENT_UNKNOWN"));
    }

    private static DocumentosPersistidos registro(boolean confiables, Map<String, String> aprobados) {
        var memoria = new HashMap<String, String>();
        DocumentosAprendidos aprendidos = new DocumentosAprendidos() {
            @Override
            public Optional<String> buscar(String hash) {
                return Optional.ofNullable(memoria.get(hash));
            }

            @Override
            public void guardar(String hash, String texto) {
                memoria.put(hash, texto);
            }
        };
        return new DocumentosPersistidos(confiables, aprobados, aprendidos);
    }

    private static Map<String, Object> extension(String hash) {
        return Map.of("persistedQuery", Map.of("version", 1, "sha256Hash", hash));
    }
}
