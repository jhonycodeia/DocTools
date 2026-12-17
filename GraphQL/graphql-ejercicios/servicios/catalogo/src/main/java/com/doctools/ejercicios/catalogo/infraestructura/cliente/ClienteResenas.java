package com.doctools.ejercicios.catalogo.infraestructura.cliente;

import com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo;
import com.doctools.ejercicios.catalogo.aplicacion.puerto.ConsultaResenas;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.client.GraphQlClientException;
import org.springframework.graphql.client.HttpSyncGraphQlClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import static com.doctools.ejercicios.catalogo.aplicacion.FalloCatalogo.Codigo.DEPENDENCIA_NO_DISPONIBLE;

/** Cliente saliente con timeout y un contrato de error estable para el consumidor. */
@Component
public class ClienteResenas implements ConsultaResenas {
    private final HttpSyncGraphQlClient cliente;

    public ClienteResenas(@Value("${ejercicios.resenas.url}") String uri) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
        var solicitudes = new JdkClientHttpRequestFactory(http);
        solicitudes.setReadTimeout(Duration.ofSeconds(2));
        this.cliente = HttpSyncGraphQlClient.create(RestClient.builder().baseUrl(uri)
                .requestFactory(solicitudes).build());
    }

    @Override
    public int contar(String libroId) {
        try {
            return cliente.document("""
                    query Contar($id: ID!) {
                      contarResenas(libroId: $id)
                    }
                    """).variable("id", libroId).retrieveSync("contarResenas").toEntity(Integer.class);
        } catch (GraphQlClientException | RestClientException error) {
            throw new FalloCatalogo(DEPENDENCIA_NO_DISPONIBLE, "El servicio de reseñas no está disponible");
        }
    }
}
