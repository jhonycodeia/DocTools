package dev.rabbithq.lab;

import dev.rabbithq.lab.application.Exercise;
import dev.rabbithq.lab.application.ExerciseCatalog;
import dev.rabbithq.lab.application.Journal;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Arranca el laboratorio y conecta los adaptadores con su catálogo de ejercicios. */
@SpringBootApplication
public class LaboratorioApplication {
    public static void main(String[] args) {
        SpringApplication.run(LaboratorioApplication.class, args);
    }

    @Bean
    ExerciseCatalog catalog(List<Exercise> exercises) {
        return new ExerciseCatalog(exercises);
    }

    @Bean
    Journal journal() {
        return new Journal(300);
    }
}
