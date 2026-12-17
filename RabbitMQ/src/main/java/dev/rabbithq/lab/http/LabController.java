package dev.rabbithq.lab.http;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.ExerciseCatalog;
import dev.rabbithq.lab.application.Journal;
import dev.rabbithq.lab.rabbit.AmqpSupport;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.amqp.AmqpException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Interfaz de prueba local. El 202 describe aceptación, el registro muestra el resultado asíncrono. */
@RestController
@RequestMapping("/api/labs")
public class LabController {
    private final ExerciseCatalog catalog;
    private final Journal journal;

    public LabController(ExerciseCatalog catalog,
            Journal journal) {
        this.catalog = catalog;
        this.journal = journal;
    }

    @GetMapping
    public List<String> exercises() {
        return catalog.ids();
    }

    @PostMapping("/{exercise}")
    public ResponseEntity<Exercise.Receipt> execute(@PathVariable String exercise, @RequestBody Exercise.Command command) {
        return ResponseEntity.accepted().body(catalog.execute(exercise, command));
    }

    @GetMapping("/observations")
    public List<Journal.Entry> observations(@RequestParam(required = false) String exercise) {
        return journal.find(exercise);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail notFound(NoSuchElementException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(AmqpSupport.Unroutable.class)
    ProblemDetail unroutable(AmqpSupport.Unroutable exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage());
    }

    @ExceptionHandler({AmqpException.class, IllegalStateException.class})
    ProblemDetail unavailable(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }
}
