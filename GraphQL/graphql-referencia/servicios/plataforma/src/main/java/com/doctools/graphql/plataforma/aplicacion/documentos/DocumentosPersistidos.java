package com.doctools.graphql.plataforma.aplicacion.documentos;

import com.doctools.graphql.plataforma.aplicacion.puerto.DocumentosAprendidos;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;

/** Resuelve APQ y los documentos aprobados por despliegue mediante SHA-256. */
public final class DocumentosPersistidos {

    public static final String TEXTO_AUSENTE = "# Documento persistido";
    public static final String EXTENSION_APQ = "persistedQuery";
    private static final Pattern HASH = Pattern.compile("[a-f0-9]{64}");
    private final boolean soloConfiables;
    private final Map<String, String> aprobados;
    private final DocumentosAprendidos aprendidos;

    public DocumentosPersistidos(boolean soloConfiables, Map<String, String> aprobados,
                                 DocumentosAprendidos aprendidos) {
        this.soloConfiables = soloConfiables;
        this.aprobados = Map.copyOf(aprobados);
        this.aprendidos = aprendidos;
    }

    public Documento resolver(String texto, Map<String, Object> extensiones) {
        boolean sinTexto = texto.isBlank() || TEXTO_AUSENTE.equals(texto);
        if (soloConfiables && (!sinTexto || !extensiones.containsKey(EXTENSION_APQ))) {
            throw new SolicitudRechazada("TRUSTED_DOCUMENT_REQUIRED", "Envíe el hash de un documento aprobado.");
        }
        if (!extensiones.containsKey(EXTENSION_APQ)) {
            return new Documento(texto, null);
        }

        String hash = leerHash(extensiones.get(EXTENSION_APQ));
        if (sinTexto) {
            String resolucion = aprobados.get(hash);
            if (resolucion == null && !soloConfiables) {
                resolucion = aprendidos.buscar(hash).orElse(null);
            }
            if (resolucion != null) {
                return new Documento(resolucion, null);
            }
            if (soloConfiables) {
                throw new SolicitudRechazada("TRUSTED_DOCUMENT_UNKNOWN", "El hash no pertenece al manifiesto.");
            }
            throw new SolicitudRechazada("PERSISTED_QUERY_NOT_FOUND", "PersistedQueryNotFound");
        }

        if (!hash.equals(sha256(texto))) {
            throw new SolicitudRechazada("PERSISTED_QUERY_HASH_MISMATCH", "El texto no corresponde al hash.");
        }
        return new Documento(texto, hash);
    }

    /** Registra el texto recibido durante APQ después de que el motor lo acepta. */
    public void registrar(Documento documento) {
        if (documento.hashParaRegistrar() != null) {
            aprendidos.guardar(documento.hashParaRegistrar(), documento.texto());
        }
    }

    public static String sha256(String texto) {
        try {
            var huella = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(huella.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("La JVM debe ofrecer SHA-256.", error);
        }
    }

    private String leerHash(Object extension) {
        if (extension instanceof Map<?, ?> parametros
                && parametros.get("version") instanceof Number version && version.doubleValue() == 1.0
                && parametros.get("sha256Hash") instanceof String hash && HASH.matcher(hash).matches()) {
            return hash;
        }
        throw new SolicitudRechazada("PERSISTED_QUERY_INVALID", "Use versión 1 y un SHA-256 hexadecimal.");
    }

    public record Documento(String texto, String hashParaRegistrar) {
    }

    /** Error de protocolo que puede devolverse sin ejecutar un resolver. */
    public static final class SolicitudRechazada extends RuntimeException {
        private final String codigo;

        public SolicitudRechazada(String codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }

        public String codigo() {
            return codigo;
        }
    }
}
