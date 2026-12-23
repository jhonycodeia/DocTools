package dev.mascotas.http;

import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Ejercicios de cabeceras, cookies y formatos de petición fuera del contrato CRUD. */
@RestController
@RequestMapping("/ejercicios/http")
public class FormatosController {

    /**
     * Devuelve los datos didácticos recibidos y establece una cookie de ejemplo.
     *
     * @param etiqueta parámetro de consulta
     * @param ejercicio cabecera del paso actual
     * @param cliente cabecera común de Karate
     * @param modo cookie simple
     * @param tema cookie de preferencias
     * @param response respuesta donde se establece la cookie
     * @return diagnóstico de los valores recibidos
     */
    @GetMapping("/eco")
    public Map<String, String> eco(
            @RequestParam(defaultValue = "") String etiqueta,
            @RequestHeader(value = "X-Ejercicio", defaultValue = "") String ejercicio,
            @RequestHeader(value = "X-Lab-Cliente", defaultValue = "") String cliente,
            @CookieValue(value = "modo", defaultValue = "") String modo,
            @CookieValue(value = "tema", defaultValue = "") String tema,
            HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("visita", "confirmada").path("/").httpOnly(true).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return Map.of("etiqueta", etiqueta, "ejercicio", ejercicio, "cliente", cliente, "modo", modo, "tema", tema);
    }

    /**
     * Lee un formulario URL-encoded.
     *
     * @param datos entradas del formulario
     * @return campos recibidos
     */
    @PostMapping(path = "/formulario", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public Map<String, String> formulario(@RequestParam Map<String, String> datos) {
        return datos;
    }

    /**
     * Inspecciona las partes de una subida sin persistir archivos.
     *
     * @param titulo campo principal
     * @param tipo campo de clasificación
     * @param archivo parte de archivo obligatoria
     * @param anexo parte de archivo opcional
     * @return metadatos y tamaños recibidos
     */
    @PostMapping(path = "/archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> archivo(@RequestParam String titulo,
                                      @RequestParam String tipo,
                                      @RequestParam MultipartFile archivo,
                                      @RequestParam(required = false) MultipartFile anexo) {
        return Map.of("titulo", titulo, "tipo", tipo, "nombre", archivo.getOriginalFilename(),
                "bytes", archivo.getSize(), "anexoBytes", anexo == null ? 0L : anexo.getSize());
    }

    /**
     * Devuelve el cuerpo XML para el ejercicio de XPath y SOAP.
     *
     * @param cuerpo documento XML recibido
     * @param accion cabecera SOAPAction de la consulta didáctica
     * @return documento XML
     */
    @PostMapping(path = "/xml", consumes = {MediaType.TEXT_XML_VALUE, MediaType.APPLICATION_XML_VALUE},
            produces = MediaType.TEXT_XML_VALUE)
    public ResponseEntity<String> xml(@RequestBody String cuerpo,
                                      @RequestHeader(value = "SOAPAction", defaultValue = "") String accion) {
        return ResponseEntity.ok().header("X-Soap-Action", accion).body(cuerpo);
    }
}
