package com.doctools.graphql.pedidos.aplicacion;

import static com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode.IDEMPOTENCY_CONFLICT;
import static com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode.INSUFFICIENT_STOCK;
import static com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderErrorCode.PRODUCT_UNAVAILABLE;

import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.CheckoutInput;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.CheckoutClaim;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.CheckoutResult;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.CheckoutSuccess;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.OrderError;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderPlaced;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Ejercicio de compra atómica, concurrencia e idempotencia por cliente. */
@Service
public class CheckoutService {

    private final PedidosStore store;
    private final Outbox outbox;
    private final CheckoutClaimCache cache;
    private final TransactionTemplate transactions;
    private final Clock clock;

    public CheckoutService(PedidosStore store, Outbox outbox, CheckoutClaimCache cache,
                           TransactionTemplate transactions, Clock clock) {
        this.store = store;
        this.outbox = outbox;
        this.cache = cache;
        this.transactions = transactions;
        this.clock = clock;
    }

    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN') and #customer == authentication.name")
    public CheckoutResult checkout(String customer, CheckoutInput input) {
        var quantities = new TreeMap<String, Integer>();
        input.items().forEach(item -> quantities.merge(item.productId(), item.quantity(), Integer::sum));
        String requestHash = fingerprint(input, quantities);
        String key = input.idempotencyKey();
        Optional<CheckoutClaim> existing = cache.get(customer, key).or(() -> store.findClaim(customer, key));
        if (existing.isPresent()) {
            return replay(customer, key, requestHash, existing.get());
        }

        var claim = new CheckoutClaim(requestHash, "o-" + UUID.randomUUID());
        CheckoutResult result = transactions.execute(transaction -> {
            if (!store.tryClaim(customer, key, claim)) {
                transaction.setRollbackOnly();
                return null;
            }
            CheckoutResult attempted = createOrder(customer, input, quantities, claim);
            if (attempted instanceof OrderError) {
                transaction.setRollbackOnly();
            }
            return attempted;
        });

        if (result == null) {
            CheckoutClaim winner = store.findClaim(customer, key).orElseThrow();
            return replay(customer, key, requestHash, winner);
        }
        if (result instanceof CheckoutSuccess) {
            cache.put(customer, key, claim);
        }
        return result;
    }

    private CheckoutResult replay(String customer, String key, String hash, CheckoutClaim claim) {
        if (!claim.requestHash().equals(hash)) {
            return OrderError.withVersion(IDEMPOTENCY_CONFLICT, "La clave corresponde a otra compra.", null);
        }
        Order order = store.find(claim.orderId(), customer).orElseThrow();
        cache.put(customer, key, claim);
        return new CheckoutSuccess(order, true);
    }

    private CheckoutResult createOrder(String customer, CheckoutInput input,
                                       Map<String, Integer> quantities, CheckoutClaim claim) {
        var lines = new ArrayList<OrderLine>(quantities.size());
        for (var entry : quantities.entrySet()) {
            String product = entry.getKey();
            int quantity = entry.getValue();
            var offer = store.lockOffer(product).orElse(null);
            if (offer == null) {
                return OrderError.withProduct(PRODUCT_UNAVAILABLE, "No hay oferta local para el producto.", product);
            }
            if (offer.available() < quantity) {
                return OrderError.withProduct(INSUFFICIENT_STOCK, "Existencias insuficientes.", product);
            }
            store.consumeInventory(product, quantity);
            lines.add(new OrderLine(product, offer.unitPriceCents(), quantity, offer.warehouseCode()));
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        long total = lines.stream().mapToLong(OrderLine::getSubtotalCents).sum();
        var order = new Order(claim.orderId(), customer, OrderStatus.PLACED, 0, now,
                input.shipping().toAddress(), total, "COP");
        store.insertOrder(order, lines);
        outbox.append(new OrderPlaced(outbox.nextSequence(), order.id(), now, total), customer);
        return new CheckoutSuccess(order, false);
    }

    private static String fingerprint(CheckoutInput input, Map<String, Integer> quantities) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        }
        catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException("SHA-256 es obligatorio en Java.", missing);
        }

        var address = input.shipping();
        update(digest, address.recipient());
        update(digest, address.street());
        update(digest, address.city());
        update(digest, address.country());
        update(digest, address.instructions());
        quantities.forEach((product, quantity) -> {
            update(digest, product);
            update(digest, quantity.toString());
        });
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void update(MessageDigest digest, String value) {
        byte[] bytes = value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(value == null ? -1 : bytes.length).array());
        digest.update(bytes);
    }
}
