package dev.rabbithq.lab.event;

import java.time.Instant;
import java.util.UUID;

/** Contrato versionado. Un evento representa un hecho y tiene identidad propia. */
public record OrderCreated(UUID eventId, int version, Instant occurredAt, String orderId, String description) {
    public static OrderCreated create(String orderId, String description) {
        return new OrderCreated(UUID.randomUUID(), 1, Instant.now(), orderId, description);
    }
}
