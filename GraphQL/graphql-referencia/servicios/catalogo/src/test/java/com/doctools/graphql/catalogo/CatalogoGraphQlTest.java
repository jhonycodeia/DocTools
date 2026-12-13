package com.doctools.graphql.catalogo;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Ejecuta el SDL, los resolvers, los cargadores por lote y las consultas SQL sobre H2 real. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:catalogo-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "referencia.seguridad.usuario=lector-pruebas",
        "referencia.seguridad.clave=lector-pruebas-local",
        "referencia.seguridad.admin-usuario=admin-pruebas",
        "referencia.seguridad.admin-clave=admin-pruebas-local"})
class CatalogoGraphQlTest {

    @Autowired
    ExecutionGraphQlService execution;

    @LocalServerPort
    int port;

    GraphQlTester graphQl;

    @BeforeEach
    void prepararCliente() {
        graphQl = ExecutionGraphQlServiceTester.create(execution);
    }

    @Test
    void navegaMultiplesNivelesYAplicaLaDirectivaDelEsquema() {
        graphQl.document("""
                query CatalogoProfundo {
                    product(by: {id: "p-keyboard"}) {
                        marketingTitle
                        category { parent { parent { parent { id } } } }
                        related { category { id } }
                        brand { website }
                    }
                }
                """).execute()
                .path("product.marketingTitle").entity(String.class).isEqualTo("TECLADO MECÁNICO DE ESCRITORIO")
                .path("product.category.parent.parent.parent.id").entity(String.class).isEqualTo("c-home")
                .path("product.related[*].category.id").entityList(String.class).contains("c-peripherals")
                .path("product.brand.website").entity(String.class).isEqualTo("https://andes.example.com");
    }

    @Test
    void validaOneOfYResuelveLaUnionConFragmentos() {
        graphQl.document("""
                { product(by: {id:"p-keyboard", sku:"TEC-MEC-001"}) { id } }
                """).execute().errors().satisfy(errors -> assertThat(errors).isNotEmpty());

        graphQl.document("""
                {
                    searchCatalog(text: "escritorio") {
                        __typename
                        ... on Product { sku }
                        ... on Category { description }
                        ... on Brand { website }
                    }
                    catalogNode(id:"b-andes") { id name ... on Brand { website } }
                }
                """).execute()
                .path("searchCatalog[*].__typename").entityList(String.class).contains("Product", "Category", "Brand")
                .path("catalogNode.name").entity(String.class).isEqualTo("Andes Escritorio");
    }

    @Test
    void ejecutaVentanasSubconsultasYKeysetConH2() {
        graphQl.document("""
                {
                    catalogReport(filter: {minimumProducts: 2}) {
                        categories { categoryId productCount }
                        inventoryRanking { productId rankInCategory aboveCategoryAverage }
                    }
                }
                """).execute()
                .path("catalogReport.categories[*].categoryId").entityList(String.class)
                .containsExactly("c-peripherals")
                .path("catalogReport.inventoryRanking[0].productId").entity(String.class).isEqualTo("p-mouse")
                .path("catalogReport.inventoryRanking[1].aboveCategoryAverage").entity(Boolean.class).isEqualTo(true);

        String cursor = graphQl.document("""
                {
                    products(filter:{statuses:[ACTIVE],inStock:true}, order:PRICE_DESC, page:{first:1}) {
                        edges { node { id } }
                        pageInfo { endCursor }
                    }
                }
                """).execute()
                .path("products.edges[0].node.id").entity(String.class).isEqualTo("p-desk")
                .path("products.pageInfo.endCursor").entity(String.class).get();

        graphQl.document("""
                query Siguiente($cursor:String!) {
                    products(filter:{statuses:[ACTIVE],inStock:true}, order:PRICE_DESC, page:{first:1,after:$cursor}) {
                        edges { node { id } }
                    }
                }
                """).variable("cursor", cursor).execute()
                .path("products.edges[0].node.id").entity(String.class).isEqualTo("p-bundle");
    }

    @Test
    void conservaCoercionEscalarDefaultsYListasConNull() {
        graphQl.document("""
                query Escalares {
                    echoScalars(input: {
                        date: "2026-12-13", timestamp: "2026-12-13T10:00:00-05:00",
                        exactAmount: 498.2201, largeCount: 5000000000,
                        traceId:"00000000-0000-4000-8000-000000000001", website: "https://example.com",
                        metadata:{features:["luz", "brillo"], version: 2}
                    }) {
                        date timestamp exactAmount largeCount traceId website metadata count optionalText
                        optionalList requiredList requiredListOfRequiredItems matrix
                    }
                }
                """).execute()
                .path("echoScalars.date").entity(String.class).isEqualTo("2026-12-13")
                .path("echoScalars.largeCount").entity(Long.class).isEqualTo(5000000000L)
                .path("echoScalars.traceId").entity(String.class).isEqualTo("00000000-0000-4000-8000-000000000001")
                .path("echoScalars.metadata.features").entityList(String.class).containsExactly("luz", "brillo")
                .path("echoScalars.count").entity(Integer.class).isEqualTo(42)
                .path("echoScalars.optionalText").valueIsNull()
                .path("echoScalars.requiredList[1]").valueIsNull()
                .path("echoScalars.matrix[1][1]").entity(Integer.class).isEqualTo(4);
    }

    @Test
    void entregaRepresentacionesFederadasEnElOrdenQueSolicitaElRouter() {
        graphQl.document("""
                query Entities($representations: [_Any!]!) {
                    _entities(representations:$representations) { ... on Product { sku category { id } } }
                }
                """).variable("representations", List.of(
                        Map.of("__typename", "Product", "id", "p-mouse"),
                        Map.of("__typename", "Product", "id", "p-keyboard")))
                .execute().path("_entities[*].sku").entityList(String.class)
                .containsExactly("RAT-ERG-001", "TEC-MEC-001");
    }

    @Test
    void protegeMutacionesYConservaLaDiferenciaEntreOmitirYEnviarNull() throws Exception {
        String doc = """
                mutation {
                    patchProduct(id:"p-keyboard", expectedVersion:0, patch:{status:ACTIVE}) {
                        product { description version } problems { code }
                    }
                }
                """;

        JsonNode readerResult = http(doc, "lector-pruebas:lector-pruebas-local");
        assertThat(readerResult.path("errors").path(0).path("extensions").path("classification").asString())
                .isEqualTo("FORBIDDEN");

        JsonNode edit = http(doc, "admin-pruebas:admin-pruebas-local");
        assertThat(edit.has("errors")).as(edit.toString()).isFalse();
        JsonNode saved = edit.path("data").path("patchProduct").path("product");
        assertThat(saved.path("description").asString()).isEqualTo("Teclado compacto para oficina.");
        assertThat(saved.path("version").asLong()).isEqualTo(1);

        JsonNode cleared = http("""
                mutation {
                    patchProduct(id:"p-keyboard", expectedVersion:1, patch:{description:null}) {
                        product { description version } problems { code }
                    }
                }
                """, "admin-pruebas:admin-pruebas-local");
        assertThat(cleared.has("errors")).as(cleared.toString()).isFalse();
        assertThat(cleared.path("data").path("patchProduct").path("product").path("description").isNull()).isTrue();
    }

    private JsonNode http(String document, String credentials) throws Exception {
        var mapper = JsonMapper.builder().build();
        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .header("Authorization", authorization)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(Map.of("query", document))))
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
            return mapper.readTree(response.body());
        }
    }
}
