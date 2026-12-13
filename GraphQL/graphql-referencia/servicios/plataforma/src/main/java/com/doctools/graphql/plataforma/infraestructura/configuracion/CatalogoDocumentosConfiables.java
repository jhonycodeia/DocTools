package com.doctools.graphql.plataforma.infraestructura.configuracion;

import com.doctools.graphql.plataforma.aplicacion.documentos.DocumentosPersistidos;
import com.doctools.graphql.plataforma.aplicacion.puerto.DocumentosAprendidos;
import org.springframework.core.io.support.ResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

/** Adaptador de recursos que convierte el manifiesto SDL del classpath al catálogo de aplicación. */
public final class CatalogoDocumentosConfiables {
    private CatalogoDocumentosConfiables() { }

    /** Carga UTF-8 sin normalizar saltos, espacios ni comentarios; cada hash usa el texto exacto. */
    public static DocumentosPersistidos cargar(PoliticaGraphQl politica, ResourcePatternResolver recursos,
                                               DocumentosAprendidos aprendidos) throws IOException {
        var aprobados = new HashMap<String, String>();
        for (var recurso : recursos.getResources(politica.documentosConfiables())) {
            try (var contenido = recurso.getInputStream()) {
                byte[] bytes = contenido.readNBytes(politica.bytesMaximosHttp() + 1);
                String documento = new String(bytes, StandardCharsets.UTF_8);
                if (documento.isBlank() || bytes.length > politica.bytesMaximosHttp()) {
                    throw new IOException("Documento confiable vacío o demasiado grande: " + recurso.getDescription());
                }
                aprobados.put(DocumentosPersistidos.sha256(documento), documento);
            }
        }
        if (politica.soloDocumentosConfiables() && aprobados.isEmpty()) {
            throw new IllegalStateException("El modo confiable requiere al menos un documento en el despliegue.");
        }
        return new DocumentosPersistidos(politica.soloDocumentosConfiables(), aprobados, aprendidos);
    }
}
