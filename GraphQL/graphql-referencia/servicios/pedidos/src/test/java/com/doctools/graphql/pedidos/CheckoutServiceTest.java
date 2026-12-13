package com.doctools.graphql.pedidos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.doctools.graphql.pedidos.aplicacion.CheckoutClaimCache;
import com.doctools.graphql.pedidos.aplicacion.CheckoutService;
import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.CheckoutInput;
import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.CheckoutLineInput;
import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.ShippingInput;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.CheckoutClaim;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.OfferSnapshot;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.CheckoutSuccess;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderError;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock PedidosStore store;
    @Mock Outbox outbox;
    @Mock CheckoutClaimCache cache;
    @Mock TransactionTemplate transactions;

    private final TransactionStatus transaction = mock(TransactionStatus.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC);
    private final ShippingInput shipping = new ShippingInput("Ana", "Calle 1", "Bogotá", "CO", null);
    private CheckoutService checkout;

    @BeforeEach
    void prepare() {
        checkout = new CheckoutService(store, outbox, cache, transactions, clock);
    }

    @Test
    void reservaEnOrdenEstableYEscribeElOutboxAntesDeCachear() {
        runTransaction();
        when(store.tryClaim(eq("ana"), eq("clave"), any())).thenReturn(true);
        when(store.lockOffer("p-a")).thenReturn(Optional.of(new OfferSnapshot("p-a", 20, "BOG", 5)));
        when(store.lockOffer("p-b")).thenReturn(Optional.of(new OfferSnapshot("p-b", 30, "BOG", 5)));
        when(outbox.nextSequence()).thenReturn(5L);

        var result = checkout.checkout("ana", new CheckoutInput("clave", shipping,
                List.of(new CheckoutLineInput("p-b", 1), new CheckoutLineInput("p-a", 2),
                        new CheckoutLineInput("p-a", 1))));

        assertThat(result).isInstanceOfSatisfying(CheckoutSuccess.class, success -> {
            assertThat(success.order().totalCents()).isEqualTo(90);
            assertThat(success.replayed()).isFalse();
        });
        var writes = inOrder(store, outbox, cache);
        writes.verify(store).lockOffer("p-a");
        writes.verify(store).consumeInventory("p-a", 3);
        writes.verify(store).lockOffer("p-b");
        writes.verify(store).insertOrder(any(Order.class), anyList());
        writes.verify(outbox).append(any(), eq("ana"));
        writes.verify(cache).put(eq("ana"), eq("clave"), any());
    }

    @Test
    void revierteElIntentoCuandoNoHayExistencias() {
        runTransaction();
        when(store.tryClaim(eq("ana"), eq("clave"), any())).thenReturn(true);
        when(store.lockOffer("p-a")).thenReturn(Optional.of(new OfferSnapshot("p-a", 20, "BOG", 1)));

        assertThat(checkout.checkout("ana", new CheckoutInput("clave", shipping,
                List.of(new CheckoutLineInput("p-a", 3)))))
                .isInstanceOfSatisfying(OrderError.class,
                        failure -> assertThat(failure.code()).isEqualTo(OrderErrorCode.INSUFFICIENT_STOCK));

        verify(transaction).setRollbackOnly();
        verifyNoInteractions(outbox);
    }

    @Test
    void reutilizaLaOperacionCuandoLaHuellaCanonicaCoincide() {
        runTransaction();
        var order = new Order("o-id", "ana", OrderStatus.PAID, 1, OffsetDateTime.now(clock),
                shipping.toAddress(), 45, "COP");
        when(store.tryClaim(eq("ana"), eq("clave"), any())).thenAnswer(call -> {
            CheckoutClaim claim = call.getArgument(2);
            when(store.findClaim("ana", "clave")).thenReturn(Optional.of(new CheckoutClaim(claim.requestHash(), order.id())));
            return false;
        });
        when(store.find("o-id", "ana")).thenReturn(Optional.of(order));

        var result = checkout.checkout("ana", new CheckoutInput("clave", shipping,
                List.of(new CheckoutLineInput("p-a", 1))));

        assertThat(result).isEqualTo(new CheckoutSuccess(order, true));
        verify(transaction).setRollbackOnly();
        verifyNoInteractions(outbox);
    }

    @Test
    void rechazaLaMismaClaveSiCambiaLaCompra() {
        when(cache.get("ana", "clave")).thenReturn(Optional.of(new CheckoutClaim("otra-huella", "o-id")));

        assertThat(checkout.checkout("ana", new CheckoutInput("clave", shipping,
                List.of(new CheckoutLineInput("p-a", 1)))))
                .isInstanceOfSatisfying(OrderError.class,
                        failure -> assertThat(failure.code()).isEqualTo(OrderErrorCode.IDEMPOTENCY_CONFLICT));

        verifyNoInteractions(store, outbox, transactions);
    }

    private void runTransaction() {
        when(transactions.execute(any())).thenAnswer(call -> {
            TransactionCallback<?> callback = call.getArgument(0);
            return callback.doInTransaction(transaction);
        });
    }
}
