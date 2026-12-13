package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderEventFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.Viewer;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.dominio.OrderEvent;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderEventKind;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Repite y sigue el historial confirmado con un cursor independiente por suscripción. */
@Service
public class OrderEventService {

    private static final int BATCH_SIZE = 100;

    private final Outbox outbox;
    private final EventWakeups wakeups;
    private final Duration interval;

    public OrderEventService(Outbox outbox, EventWakeups wakeups,
                             @Value("${pedidos.eventos.intervalo:PT1S}") Duration interval) {
        this.outbox = outbox;
        this.wakeups = wakeups;
        this.interval = interval;
    }

    public Flux<OrderEvent> events(Viewer viewer, OrderEventFilter filter) {
        var criteria = filter == null ? new OrderEventFilter(null, null, null) : filter;
        return Flux.defer(() -> {
            var cursor = new AtomicLong(criteria.afterSequence() == null ? outbox.watermark() : criteria.afterSequence());
            return Flux.merge(Flux.interval(Duration.ZERO, interval), wakeups.signals())
                    .onBackpressureLatest()
                    .concatMap(signal -> Mono.fromCallable(() -> {
                                var batch = outbox.after(cursor.get(), viewer.ownerFilter(), criteria.orderId(), BATCH_SIZE);
                                if (!batch.isEmpty()) {
                                    cursor.set(batch.getLast().sequence());
                                }
                                return batch;
                            })
                            .subscribeOn(Schedulers.boundedElastic()), 1)
                    .concatMapIterable(batch -> batch)
                    .filter(event -> criteria.kinds() == null || criteria.kinds().contains(event.getKind()));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Flux<OrderStatusChanged> statusChanged(Viewer viewer, String orderId, Long afterSequence) {
        return events(viewer, new OrderEventFilter(orderId, List.of(OrderEventKind.STATUS_CHANGED), afterSequence))
                .cast(OrderStatusChanged.class);
    }
}
