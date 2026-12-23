package com.doctools.springreactive;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import io.karatelabs.core.Runner;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "lab.sqs.cola-url=https://sqs.us-east-1.amazonaws.com/123456789012/lab")
@ActiveProfiles({"test", "sqs"})
class ApiKarateTest {
    @MockitoBean
    private SqsAsyncClient sqs;

    @LocalServerPort
    private int puerto;

    @Test
    public void contratosHttp() {
        when(sqs.sendMessage(any(SendMessageRequest.class))).thenReturn(CompletableFuture.completedFuture(
                SendMessageResponse.builder().messageId("sqs-prueba").build()));
        String urlDePruebas = System.getenv().getOrDefault("LAB_TEST_R2DBC_URL", "");
        String reportes = urlDePruebas.startsWith("r2dbc:postgresql:")
                ? "target/karate-postgres-reports" : "target/karate-reports";
        var suite = Runner.path("classpath:karate")
                .systemProperty("lab.baseUrl", "http://127.0.0.1:" + puerto)
                .outputDir(reportes)
                .outputHtmlReport(true)
                .outputJunitXml(true)
                .backupOutputDir(false)
                .parallel(1);
        assertFalse(suite.isFailed(), () -> String.join(System.lineSeparator(), suite.getErrors()));
    }
}
