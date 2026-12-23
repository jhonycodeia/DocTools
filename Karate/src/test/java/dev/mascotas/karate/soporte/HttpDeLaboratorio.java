package dev.mascotas.karate.soporte;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/** Puente Java para comprobar cómo responde el servidor a una petición CONNECT. */
public final class HttpDeLaboratorio {

    private HttpDeLaboratorio() {
    }

    /**
     * Envía CONNECT en formato de autoridad al servidor de pruebas local.
     *
     * @param puerto puerto del Tomcat iniciado para la suite
     * @return estado HTTP de la respuesta
     * @throws IOException si falla el intercambio por el socket local
     */
    public static int estadoConnect(int puerto) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), puerto), 2_000);
            socket.setSoTimeout(2_000);
            String destino = "127.0.0.1:" + puerto;
            String solicitud = "CONNECT " + destino + " HTTP/1.1\r\nHost: " + destino + "\r\nConnection: close\r\n\r\n";
            socket.getOutputStream().write(solicitud.getBytes(StandardCharsets.US_ASCII));

            var lector = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
            String linea = lector.readLine();
            if (linea == null || !linea.startsWith("HTTP/")) {
                throw new IOException("El servidor no devolvió una línea de estado HTTP");
            }
            return Integer.parseInt(linea.split(" ", 3)[1]);
        }
    }

    /**
     * Extrae el puerto de la URL local que inyecta el runner.
     *
     * @param url URL del servidor HTTP de pruebas
     * @return puerto TCP
     */
    public static int puerto(String url) {
        return URI.create(url).getPort();
    }
}
