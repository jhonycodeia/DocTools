package dev.rabbithq.lab.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Localiza un caso de uso sin conocer Spring, RabbitMQ ni HTTP. */
public final class ExerciseCatalog {
    private final Map<String, Exercise> exercises;

    public ExerciseCatalog(Collection<Exercise> exercises) {
        this.exercises = exercises.stream()
                .collect(Collectors.toUnmodifiableMap(Exercise::id, Function.identity()));
    }

    public List<String> ids() {
        return exercises.keySet().stream().sorted().toList();
    }

    public Exercise.Receipt execute(String id, Exercise.Command command) {
        var exercise = exercises.get(id);
        if (exercise == null) {
            throw new NoSuchElementException("Ejercicio desconocido: " + id);
        }
        return exercise.execute(command);
    }
}
