package com.doctools.graphql.plataforma.adaptador.configuracion;

import com.doctools.graphql.plataforma.adaptador.configuracion.PlataformaGraphQlConfiguration;
import com.doctools.graphql.plataforma.aplicacion.documentos.DocumentosPersistidos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.data.federation.EntityMapping;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica la cadena real HTTP, el transporte Spring y las instrumentaciones de GraphQL Java. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        classes = PlataformaHttpTest.Configuracion.class,
        properties = {"referencia.graphql.profundidad-maxima=5", "referencia.graphql.complejidad-maxima=20",
                "spring.graphql.websocket.path=/graphql"})
class PlataformaHttpTest {

    @LocalServerPort
    private int puerto;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void exigeAutenticacionYAplicaRolEnCampo() throws Exception {
        assertThat(enviar(Map.of("query", "{ zonaAdmin }"), null).statusCode()).isEqualTo(401);
        assertThat(enviar(Map.of("query", "{ zonaAdmin }"), "cliente:cliente-local").body()).contains("FORBIDDEN");
        assertThat(enviar(Map.of("query", "{ zonaAdmin }"), "admin:admin-local").body()).contains("permitida");
    }

    @Test
    void validaInputConJakarta() throws Exception {
        var respuesta = enviar(Map.of("query", "mutation { confirmar(input: {codigo: \"\"}) }"),
                "cliente:cliente-local");
        assertThat(respuesta.body()).contains("ENTRADA_INVALIDA", "codigo");
    }

    @Test
    void aceptaApqSoloHashYRecuerdaElReenvioConTexto() throws Exception {
        String consulta = "query SolamenteHash { nodo { id } }";
        var extension = Map.of("persistedQuery", Map.of("version", 1,
                "sha256Hash", DocumentosPersistidos.sha256(consulta)));
        var hash = Map.<String, Object>of("extensions", extension, "operationName", "SolamenteHash");

        assertThat(enviar(hash, "cliente:cliente-local").body()).contains("PERSISTED_QUERY_NOT_FOUND");
        assertThat(enviar(Map.of("query", consulta, "extensions", extension), "cliente:cliente-local").body())
                .contains("raiz");
        assertThat(enviar(hash, "cliente:cliente-local").body()).contains("raiz");
    }

    @Test
    void abortaDocumentosProfundosOCostosos() throws Exception {
        var profundo = enviar(Map.of("query", "{ nodo { hijo { hijo { hijo { hijo { id } } } } } }"),
                "cliente:cliente-local");
        assertThat(profundo.body()).containsIgnoringCase("depth");
        var costoso = enviar(Map.of("query", "{ nodo(first: 99) { id } }"), "cliente:cliente-local");
        assertThat(costoso.body()).containsIgnoringCase("complexity");
    }

    @Test
    void cortaCuerpoExcesivoAntesDeParsear() throws Exception {
        var enorme = enviar(Map.of("query", " ".repeat(65536) + "{ nodo { id } }"), "cliente:cliente-local");
        assertThat(enorme.statusCode()).isEqualTo(413);
    }

    @Test
    void propagaUsuarioDelHandshakeWebSocketAlResolver() throws Exception {
        var mensajes = new LinkedBlockingQueue<String>();
        try (var cliente = HttpClient.newHttpClient()) {
            var conexion = cliente.newWebSocketBuilder().subprotocols("graphql-transport-ws")
                    .header("Authorization", cabeceraBasic("admin:admin-local"))
                    .buildAsync(URI.create("ws://127.0.0.1:" + puerto + "/graphql"), new WebSocket.Listener() {
                        private final StringBuilder mensaje = new StringBuilder();

                        @Override
                        public CompletionStage<?> onText(WebSocket socket, CharSequence datos, boolean ultimo) {
                            mensaje.append(datos);
                            if (ultimo) {
                                mensajes.add(mensaje.toString());
                                mensaje.setLength(0);
                            }
                            socket.request(1);
                            return null;
                        }
                    }).orTimeout(5, TimeUnit.SECONDS).join();

            try {
                conexion.sendText("{\"type\":\"connection_init\"}", true).join();
                assertThat(mensajes.poll(5, TimeUnit.SECONDS)).contains("connection_ack");
                conexion.sendText("""
                        {"id":"1","type":"subscribe","payload":{"query":"subscription { avisoAdmin }"}}
                        """, true).join();
                assertThat(mensajes.poll(5, TimeUnit.SECONDS)).contains("next", "admin-autorizado");
            } finally {
                conexion.abort();
            }
        }
    }

    private HttpResponse<String> enviar(Map<String, Object> cuerpo, String credenciales)
            throws IOException, InterruptedException {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + puerto + "/graphql"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(mapper.writeValueAsBytes(cuerpo)));
        if (credenciales != null) {
            builder.header("Authorization", cabeceraBasic(credenciales));
        }
        try (var cliente = HttpClient.newHttpClient()) {
            return cliente.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private String cabeceraBasic(String credenciales) {
        return "Basic " + Base64.getEncoder().encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import({PlataformaGraphQlConfiguration.class, Controles.class})
    static class Configuracion {
    }

    @Controller
    static class Controles {
        @QueryMapping
        public Nodo nodo(@Argument Integer first) {
            return new Nodo("raiz");
        }

        @EntityMapping("Nodo")
        public Nodo nodoPorId(@Argument String id) {
            return new Nodo(id);
        }

        @QueryMapping
        @PreAuthorize("hasRole('ADMIN')")
        public String zonaAdmin() {
            return "permitida";
        }

        @MutationMapping
        public String confirmar(@Argument @Valid Confirmacion input) {
            return input.codigo();
        }

        @SubscriptionMapping
        @PreAuthorize("hasRole('ADMIN')")
        public Flux<String> avisoAdmin() {
            return Flux.just("admin-autorizado");
        }
    }

    public record Nodo(String id) {
        public Nodo hijo() {
            return this;
        }
    }

    public record Confirmacion(@NotBlank String codigo) {
    }
}
