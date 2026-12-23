package dev.mascotas.errores;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Ejercicio de respuestas de error con Problem Details. */
@RestControllerAdvice
public class ErroresHttp extends ResponseEntityExceptionHandler {

    /**
     * Agrega errores por campo al cuerpo estándar que emite Spring MVC.
     *
     * @param error excepción de la validación
     * @param headers cabeceras de respuesta
     * @param status estado elegido por Spring MVC
     * @param request solicitud HTTP
     * @return respuesta con el cuerpo Problem Details
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException error,
                                                                 HttpHeaders headers, HttpStatusCode status,
                                                                 WebRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError campo : error.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(campo.getField(), campo.getDefaultMessage());
        }

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Datos de mascota inválidos");
        problema.setProperty("campos", campos);
        return handleExceptionInternal(error, problema, headers, status, request);
    }
}
