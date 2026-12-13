package com.doctools.graphql.plataforma.adaptador.http;

import com.doctools.graphql.plataforma.aplicacion.documentos.DocumentosPersistidos;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;

/**
 * Adapta el POST con solo hash al transporte de Spring y acota los bytes leídos, aun con cuerpo fragmentado.
 * La resolución del hash y las decisiones de confianza siguen en el interceptor GraphQL.
 */
public final class DocumentoPersistidoHttpFilter extends OncePerRequestFilter {

    private static final TypeReference<Map<String, Object>> CUERPO_JSON = new TypeReference<>() { };

    private final String ruta;
    private final int maximo;
    private final ObjectMapper mapper;

    public DocumentoPersistidoHttpFilter(String ruta, int maximo, ObjectMapper mapper) {
        this.ruta = ruta;
        this.maximo = maximo;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest solicitud) {
        return !"POST".equals(solicitud.getMethod())
                || !solicitud.getRequestURI().equals(solicitud.getContextPath() + ruta);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        byte[] cuerpo = solicitud.getInputStream().readNBytes(maximo + 1);
        if (cuerpo.length > maximo) {
            respuesta.sendError(413, "El cuerpo GraphQL supera el límite permitido.");
            return;
        }
        cadena.doFilter(new SolicitudConCuerpo(solicitud, completarPeticionPersistida(cuerpo)), respuesta);
    }

    private byte[] completarPeticionPersistida(byte[] cuerpo) {
        try {
            Map<String, Object> datos = mapper.readValue(cuerpo, CUERPO_JSON);
            if (datos != null && datos.get("extensions") instanceof Map<?, ?> extensiones
                    && extensiones.containsKey(DocumentosPersistidos.EXTENSION_APQ)
                    && (datos.get("query") == null || datos.get("query") instanceof String texto && texto.isBlank())) {
                datos.put("query", DocumentosPersistidos.TEXTO_AUSENTE);
                return mapper.writeValueAsBytes(datos);
            }
        } catch (JacksonException error) {
            // El transporte de Spring produce la respuesta oficial de JSON inválido.
        }
        return cuerpo;
    }

    /** Reproduce el cuerpo para que Spring mantenga su enrutamiento y validaciones de transporte. */
    private static final class SolicitudConCuerpo extends HttpServletRequestWrapper {
        private final byte[] cuerpo;

        SolicitudConCuerpo(HttpServletRequest solicitud, byte[] cuerpo) {
            super(solicitud);
            this.cuerpo = cuerpo;
        }

        @Override
        public int getContentLength() {
            return cuerpo.length;
        }

        @Override
        public long getContentLengthLong() {
            return cuerpo.length;
        }

        @Override
        public String getHeader(String name) {
            return HttpHeaders.CONTENT_LENGTH.equalsIgnoreCase(name) ? Integer.toString(cuerpo.length)
                    : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return HttpHeaders.CONTENT_LENGTH.equalsIgnoreCase(name)
                    ? Collections.enumeration(java.util.List.of(Integer.toString(cuerpo.length)))
                    : super.getHeaders(name);
        }

        @Override
        public ServletInputStream getInputStream() {
            var entrada = new ByteArrayInputStream(cuerpo);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return entrada.read();
                }

                @Override
                public int read(byte[] bytes, int inicio, int longitud) {
                    return entrada.read(bytes, inicio, longitud);
                }

                @Override
                public boolean isFinished() {
                    return entrada.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return !isFinished();
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new IllegalStateException("El transporte GraphQL MVC lee este cuerpo de forma síncrona.");
                }
            };
        }
    }
}
