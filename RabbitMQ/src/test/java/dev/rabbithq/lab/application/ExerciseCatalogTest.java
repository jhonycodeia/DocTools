package dev.rabbithq.lab.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExerciseCatalogTest {
    @Test
    void ordenaYDelegaAlEjercicioSolicitado() {
        var catalog = new ExerciseCatalog(List.of(stub("topic"), stub("classic")));
        assertThat(catalog.ids()).containsExactly("classic", "topic");
        assertThat(catalog.execute("topic", new Exercise.Command("pedido", null, null, null)).detail())
                .isEqualTo("topic/pedido");
    }

    @Test
    void fallaParaEjercicioDesconocido() {
        var catalog = new ExerciseCatalog(List.of());
        assertThatExceptionOfType(NoSuchElementException.class)
                .isThrownBy(() -> catalog.execute("inventado", new Exercise.Command("pedido", null, null, null)));
    }

    @Test
    void rechazaIdentificadoresDuplicados() {
        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> new ExerciseCatalog(List.of(stub("classic"), stub("classic"))));
    }

    @Test
    void validaLongitudesYRutas() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Exercise.Command(" ", null, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new Exercise.Command("ok", "with space", null, null));
        assertThat(new Exercise.Command("ok", null, null, null).keyOr("default")).isEqualTo("default");
    }

    private static Exercise stub(String name) {
        return new Exercise() {
            @Override
            public String id() {
                return name;
            }

            @Override
            public Receipt execute(Command command) {
                return new Receipt(UUID.randomUUID(), "confirmado", name + "/" + command.text());
            }
        };
    }
}
