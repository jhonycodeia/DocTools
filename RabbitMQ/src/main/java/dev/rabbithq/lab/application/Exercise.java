package dev.rabbithq.lab.application;

import java.util.Objects;
import java.util.UUID;

/** Puerto de entrada común. Cada adaptador decide cómo interpretar clave y opción. */
public interface Exercise {
    String id();

    Receipt execute(Command command);

    record Command(String text, String key, String option, Long number) {
        public Command {
            if (text == null || text.isBlank() || text.length() > 2048) {
                throw new IllegalArgumentException("text debe contener entre 1 y 2048 caracteres");
            }
            if (key != null && (key.length() > 120 || !key.matches("[a-zA-Z0-9_.-]+"))) {
                throw new IllegalArgumentException("key admite 1 a 120 letras ASCII, dígitos, puntos, guiones o guiones bajos");
            }
            if (option != null && (option.length() > 80 || option.isBlank())) {
                throw new IllegalArgumentException("option debe contener entre 1 y 80 caracteres");
            }
        }

        public String keyOr(String value) {
            return Objects.requireNonNullElse(key, value);
        }

        public String optionOr(String value) {
            return Objects.requireNonNullElse(option, value);
        }
    }

    record Receipt(UUID id, String status, String detail) {}
}
