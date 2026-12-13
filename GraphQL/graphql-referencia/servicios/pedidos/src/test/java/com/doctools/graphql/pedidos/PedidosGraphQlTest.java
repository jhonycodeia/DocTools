package com.doctools.graphql.pedidos;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Verifica el contrato ejecutable, incluido HTTP, suscripciones WS, H2 y permisos de método. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PedidosGraphQlTest {

    private static final String CLIENTE = "cliente:cliente-local";
    private static final String ADMIN = "admin:admin-local";
    private static final String CHECKOUT = """
            mutation Comprar($input: CheckoutInput!) {
              checkout(input: $input) {
                __typename
                ... on CheckoutSuccess {
                  replayed
                  order { id customer status totalCents lines { productId quantity subtotalCents } }
                }
                ... on OrderError { code productId }
              }
            }
            """;

    @LocalServerPort int port;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    @Test
    void exigeBasicYLimitaElReporteAlAdministrador() throws Exception {
        var unauthorized = send(null, "{ orders { id } }", Map.of());
        assertThat(unauthorized.statusCode()).isEqualTo(401);

        var denied = request(CLIENTE, "{ orderSalesReport { productId } }", Map.of());
        assertThat(denied.path("errors").isArray()).isTrue();

        var report = request(ADMIN, "{ orderSalesReport { productId orderCount totalCents salesRank } }", Map.of());
        assertThat(report.has("errors")).as(report.toString()).isFalse();
        assertThat(report.at("/data/orderSalesReport/0/productId").asString()).isEqualTo("p-keyboard");
    }

    @Test
    void consultaLaEntidadConElPesoEntregadoPorRouter() throws Exception {
        var response = request(CLIENTE, """
                query Entidad($representations: [_Any!]!) {
                  _entities(representations: $representations) {
                    ... on Product { id shippingEstimateCents }
                  }
                }
                """, Map.of("representations", List.of(Map.of(
                "__typename", "Product", "id", "p-keyboard", "weightGrams", 850))));
        assertThat(response.has("errors")).as(response.toString()).isFalse();
        assertThat(response.at("/data/_entities/0/shippingEstimateCents").asInt()).isEqualTo(1040);

        var order = request(CLIENTE, """
                { order(id: "o-demo") { id shipping { city } lines { product { id warehouseCode } } } }
                """, Map.of());
        assertThat(order.has("errors")).as(order.toString()).isFalse();
        assertThat(order.at("/data/order/lines/0/product/warehouseCode").asString()).isEqualTo("BOG-01");
    }

    @Test
    void validaObjetosAnidadosYRevierteReservasParciales() throws Exception {
        var invalid = request(CLIENTE, CHECKOUT,
                checkout("invalid", List.of(Map.of("productId", "p-keyboard", "quantity", 0))));
        assertThat(invalid.path("errors").isArray()).isTrue();

        var before = inventory("p-keyboard");
        var failed = request(CLIENTE, CHECKOUT, checkout("rollback", List.of(
                Map.of("productId", "p-keyboard", "quantity", 1),
                Map.of("productId", "p-zz-not-found", "quantity", 1))));
        assertThat(failed.at("/data/checkout/code").asString()).as(failed.toString()).isEqualTo("PRODUCT_UNAVAILABLE");
        assertThat(inventory("p-keyboard")).isEqualTo(before);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM checkout_claim WHERE idem_key = 'rollback'").query(Integer.class).single())
                .isZero();
    }

    @Test
    void dosSolicitudesConcurrentesConLaMismaClaveConfirmanUnaSolaVez() throws Exception {
        var variables = checkout("carrera-integracion", List.of(Map.of("productId", "p-mouse", "quantity", 1)));
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = executor.submit(() -> request(CLIENTE, CHECKOUT, variables));
            var b = executor.submit(() -> request(CLIENTE, CHECKOUT, variables));
            JsonNode first = a.get(12, TimeUnit.SECONDS);
            JsonNode second = b.get(12, TimeUnit.SECONDS);

            assertThat(first.has("errors")).as(first.toString()).isFalse();
            assertThat(second.has("errors")).as(second.toString()).isFalse();
            String orderId = first.at("/data/checkout/order/id").asString();
            assertThat(orderId).startsWith("o-");
            assertThat(second.at("/data/checkout/order/id").asString()).isEqualTo(orderId);
            assertThat(first.at("/data/checkout/replayed").asBoolean())
                    .isNotEqualTo(second.at("/data/checkout/replayed").asBoolean());
            assertThat(jdbc.sql("SELECT COUNT(*) FROM order_outbox WHERE order_id = :order")
                    .param("order", orderId).query(Integer.class).single()).isEqualTo(1);
        }
    }

    @Test
    void reproduceElEventoDeSiembraPorGraphQlTransportWs() throws Exception {
        var next = new CompletableFuture<JsonNode>();
        WebSocket socket = http.newWebSocketBuilder().header("Authorization", authorization(CLIENTE))
                .subprotocols("graphql-transport-ws")
                .connectTimeout(Duration.ofSeconds(3))
                .buildAsync(URI.create("ws://127.0.0.1:" + port + "/graphql"), new WebSocket.Listener() {

                    private final StringBuilder frame = new StringBuilder();

                    @Override
                    public void onOpen(WebSocket connection) {
                        connection.request(1);
                        connection.sendText("""
                                {"type":"connection_init"}
                                """, true);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket connection, CharSequence data, boolean last) {
                        frame.append(data);
                        if (last) {
                            JsonNode message = json.readTree(frame.toString());
                            frame.setLength(0);
                            switch (message.path("type").asString()) {
                                case "connection_ack" -> {
                                    String query = """
                                            subscription {
                                              orderEvents(filter: {orderId: "o-demo", afterSequence: 0}) {
                                                __typename sequence orderId
                                              }
                                            }
                                            """;
                                    connection.sendText(json.writeValueAsString(Map.of(
                                            "id", "1", "type", "subscribe", "payload", Map.of("query", query))), true);
                                }
                                case "next", "error" -> next.complete(message);
                                default -> { }
                            }
                        }
                        connection.request(1);
                        return null;
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket connection, int status, String reason) {
                        next.completeExceptionally(new IllegalStateException("WebSocket " + status + " " + reason));
                        return CompletableFuture.completedFuture(null);
                    }

                    @Override
                    public void onError(WebSocket connection, Throwable error) {
                        next.completeExceptionally(error);
                    }
                }).get(5, TimeUnit.SECONDS);
        try {
            JsonNode result = next.get(8, TimeUnit.SECONDS);
            assertThat(result.at("/payload/data/orderEvents/__typename").asString()).as(result.toString())
                    .isEqualTo("OrderPlaced");
            assertThat(result.at("/payload/data/orderEvents/sequence").asLong()).isEqualTo(1);
        }
        finally {
            socket.abort();
        }
    }

    private HttpResponse<String> send(String credentials, String graphQl, Map<String, ?> variables) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of(
                        "query", graphQl, "variables", variables))));
        if (credentials != null) {
            request.header("Authorization", authorization(credentials));
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode request(String credentials, String graphQl, Map<String, ?> variables) throws Exception {
        var response = send(credentials, graphQl, variables);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json.readTree(response.body());
    }

    private static String authorization(String credentials) {
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private int inventory(String product) {
        return jdbc.sql("SELECT available FROM offer_snapshot WHERE product_id = :product")
                .param("product", product).query(Integer.class).single();
    }

    private static Map<String, ?> checkout(String key, List<Map<String, Object>> lines) {
        return Map.of("input", Map.of("idempotencyKey", key, "items", lines, "shipping",
                Map.of("recipient", "Ana", "street", "Calle 1", "city", "Bogotá", "country", "CO")));
    }
}
