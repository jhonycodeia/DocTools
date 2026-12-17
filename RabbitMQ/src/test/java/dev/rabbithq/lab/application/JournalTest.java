package dev.rabbithq.lab.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class JournalTest {
    @Test
    void conservaSoloLasEntradasRecientesYFiltraPorEjercicio() {
        var journal = new Journal(2);
        journal.record("classic", "q1", "1", "caducado", "");
        journal.record("classic", "q1", "2", "vigente", "");
        journal.record("headers", "q2", "3", "otro", "");

        assertThat(journal.find(null)).extracting(Journal.Entry::messageId).containsExactly("2", "3");
        assertThat(journal.find("classic")).extracting(Journal.Entry::payload).containsExactly("vigente");
        assertThat(journal.find("inexistente")).isEmpty();
    }
}
