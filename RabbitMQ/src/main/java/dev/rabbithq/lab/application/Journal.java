package dev.rabbithq.lab.application;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Observador didáctico acotado por instancia. El stream y PostgreSQL ofrecen persistencia por separado. */
public final class Journal {
    private static final Logger LOG = LoggerFactory.getLogger(Journal.class);
    private final Deque<Entry> entries = new ArrayDeque<>();
    private final int capacity;

    public Journal(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity debe ser positiva");
        }
        this.capacity = capacity;
    }

    public synchronized void record(String exercise, String source, String messageId, String payload, String detail) {
        if (entries.size() == capacity) {
            entries.removeFirst();
        }
        entries.addLast(new Entry(Instant.now(), exercise, source, messageId, payload, detail));
        LOG.info("ejercicio={} origen={} id={} detalle={}", exercise, source, messageId, detail);
    }

    public synchronized List<Entry> find(String exercise) {
        return entries.stream().filter(entry -> exercise == null || entry.exercise().equals(exercise)).toList();
    }

    public record Entry(Instant timestamp, String exercise, String source, String messageId, String payload,
                        String detail) {}
}
