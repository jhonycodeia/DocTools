package com.doctools.graphql.pedidos.infraestructura;

import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderSalesRow;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderSort;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore.Outbox;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.Order.ShippingAddress;
import com.doctools.graphql.pedidos.dominio.OrderEvent;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderEventKind;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderPlaced;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Adaptador JDBC que parametriza valores y agrupa la carga de detalles. */
@Repository
public class JdbcPedidosStore implements PedidosStore, Outbox {

    private static final RowMapper<Order> ORDER = (rs, row) -> new Order(
            rs.getString("id"), rs.getString("customer"), OrderStatus.valueOf(rs.getString("status")),
            rs.getInt("version"), rs.getObject("created_at", OffsetDateTime.class),
            new ShippingAddress(rs.getString("recipient"), rs.getString("street"), rs.getString("city"),
                    rs.getString("country"), rs.getString("instructions")),
            rs.getLong("total_cents"), rs.getString("currency"));

    private static final RowMapper<OrderEvent> EVENT = (rs, row) -> {
        long sequence = rs.getLong("sequence");
        String id = rs.getString("order_id");
        OffsetDateTime at = rs.getObject("occurred_at", OffsetDateTime.class);
        return switch (OrderEventKind.valueOf(rs.getString("kind"))) {
            case PLACED -> new OrderPlaced(sequence, id, at, rs.getLong("total_cents"));
            case STATUS_CHANGED -> new OrderStatusChanged(sequence, id, at,
                    OrderStatus.valueOf(rs.getString("previous_status")),
                    OrderStatus.valueOf(rs.getString("next_status")), rs.getInt("order_version"));
        };
    };

    private final JdbcClient jdbc;

    public JdbcPedidosStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Order> find(String id, String owner) {
        return jdbc.sql("""
                SELECT * FROM purchase_order
                WHERE id = :id AND (:owner IS NULL OR customer = :owner)
                """)
                .param("id", id).param("owner", owner, Types.VARCHAR)
                .query(ORDER).optional();
    }

    @Override
    public List<Order> findAll(String owner, OrderFilter filter, int limit) {
        OrderSort sort = filter.sort() == null ? OrderSort.NEWEST : filter.sort();
        String orderBy = switch (sort) {
            case NEWEST -> "created_at DESC, id";
            case OLDEST -> "created_at ASC, id";
            case TOTAL_DESC -> "total_cents DESC, id";
        };
        return jdbc.sql("""
                SELECT * FROM purchase_order
                WHERE (:owner IS NULL OR customer = :owner)
                  AND (:status IS NULL OR status = :status)
                  AND (:created_since IS NULL OR created_at >= :created_since)
                ORDER BY %s
                LIMIT :limit
                """.formatted(orderBy))
                .param("owner", owner, Types.VARCHAR)
                .param("status", filter.status() == null ? null : filter.status().name(), Types.VARCHAR)
                .param("created_since", filter.createdSince(), Types.TIMESTAMP_WITH_TIMEZONE)
                .param("limit", limit)
                .query(ORDER).list();
    }

    @Override
    public Map<String, List<OrderLine>> findLines(Collection<String> orderIds) {
        if (orderIds.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql("""
                SELECT order_id, product_id, unit_price_cents, quantity, warehouse_code
                FROM purchase_line
                WHERE order_id IN (:ids)
                ORDER BY order_id, product_id
                """)
                .param("ids", orderIds)
                .query((ResultSetExtractor<Map<String, List<OrderLine>>>) rows -> {
                    Map<String, List<OrderLine>> result = new LinkedHashMap<>();
                    while (rows.next()) {
                        var line = new OrderLine(rows.getString("product_id"), rows.getInt("unit_price_cents"),
                                rows.getInt("quantity"), rows.getString("warehouse_code"));
                        result.computeIfAbsent(rows.getString("order_id"), id -> new ArrayList<>()).add(line);
                    }
                    return result;
                });
    }

    @Override
    public List<OrderSalesRow> salesReport(OffsetDateTime createdSince, int limit) {
        return jdbc.sql("""
                WITH sales AS (
                    SELECT l.product_id, COUNT(DISTINCT l.order_id) AS order_count,
                           SUM(l.quantity) AS units, SUM(CAST(l.unit_price_cents AS BIGINT) * l.quantity) AS total
                    FROM purchase_line l
                    JOIN purchase_order o ON o.id = l.order_id
                    WHERE o.status <> 'CANCELLED' AND (:since IS NULL OR o.created_at >= :since)
                    GROUP BY l.product_id
                )
                SELECT sales.*, DENSE_RANK() OVER (ORDER BY total DESC) AS sales_rank
                FROM sales
                ORDER BY sales_rank, product_id
                LIMIT :limit
                """)
                .param("since", createdSince, Types.TIMESTAMP_WITH_TIMEZONE).param("limit", limit)
                .query((rs, row) -> new OrderSalesRow(rs.getString("product_id"), rs.getLong("order_count"),
                        rs.getLong("units"), rs.getLong("total"), rs.getLong("sales_rank")))
                .list();
    }

    @Override
    public Optional<CheckoutClaim> findClaim(String customer, String key) {
        return jdbc.sql("""
                SELECT request_hash, order_id FROM checkout_claim
                WHERE customer = :customer AND idem_key = :key
                """)
                .param("customer", customer).param("key", key)
                .query((rs, row) -> new CheckoutClaim(rs.getString("request_hash"), rs.getString("order_id")))
                .optional();
    }

    @Override
    public boolean tryClaim(String customer, String key, CheckoutClaim claim) {
        try {
            jdbc.sql("""
                    INSERT INTO checkout_claim (customer, idem_key, request_hash, order_id)
                    VALUES (:customer, :key, :hash, :id)
                    """)
                    .param("customer", customer).param("key", key)
                    .param("hash", claim.requestHash()).param("id", claim.orderId())
                    .update();
            return true;
        }
        catch (DuplicateKeyException duplicate) {
            return false;
        }
    }

    @Override
    public Optional<OfferSnapshot> lockOffer(String productId) {
        return jdbc.sql("""
                SELECT product_id, unit_price_cents, warehouse_code, available
                FROM offer_snapshot WHERE product_id = :product FOR UPDATE
                """)
                .param("product", productId)
                .query((rs, row) -> new OfferSnapshot(rs.getString("product_id"),
                        rs.getInt("unit_price_cents"), rs.getString("warehouse_code"), rs.getInt("available")))
                .optional();
    }

    @Override
    public void consumeInventory(String productId, int units) {
        int changed = jdbc.sql("UPDATE offer_snapshot SET available = available - :units WHERE product_id = :product")
                .param("units", units).param("product", productId).update();
        if (changed != 1) {
            throw new IllegalStateException("El producto de la instantánea desapareció durante una actualización.");
        }
    }

    @Override
    public void insertOrder(Order order, List<OrderLine> lines) {
        ShippingAddress address = order.shipping();
        jdbc.sql("""
                INSERT INTO purchase_order (id, customer, status, version, created_at, total_cents, currency,
                                            recipient, street, city, country, instructions)
                VALUES (:id, :customer, :status, :version, :created, :total, :currency,
                        :recipient, :street, :city, :country, :instructions)
                """)
                .param("id", order.id()).param("customer", order.customer())
                .param("status", order.status().name()).param("version", order.version())
                .param("created", order.createdAt()).param("total", order.totalCents())
                .param("currency", order.currency()).param("recipient", address.recipient())
                .param("street", address.street()).param("city", address.city())
                .param("country", address.country()).param("instructions", address.instructions(), Types.VARCHAR)
                .update();

        for (OrderLine line : lines) {
            jdbc.sql("""
                    INSERT INTO purchase_line (order_id, product_id, unit_price_cents, quantity, warehouse_code)
                    VALUES (:order, :product, :price, :quantity, :warehouse)
                    """)
                    .param("order", order.id()).param("product", line.productId())
                    .param("price", line.unitPriceCents()).param("quantity", line.quantity())
                    .param("warehouse", line.warehouseCode())
                    .update();
        }
    }

    @Override
    public boolean compareAndSetStatus(String id, int expectedVersion, OrderStatus status) {
        return jdbc.sql("""
                UPDATE purchase_order SET status = :status, version = version + 1
                WHERE id = :id AND version = :version
                """)
                .param("id", id).param("version", expectedVersion).param("status", status.name())
                .update() == 1;
    }

    @Override
    public long nextSequence() {
        jdbc.sql("UPDATE event_clock SET last_sequence = last_sequence + 1 WHERE control_id = 1").update();
        return watermark();
    }

    @Override
    public void append(OrderEvent event, String customer) {
        long total = 0;
        int version = 0;
        String previous = null;
        String current = null;
        if (event instanceof OrderPlaced placed) {
            total = placed.totalCents();
        }
        if (event instanceof OrderStatusChanged changed) {
            previous = changed.previousStatus().name();
            current = changed.status().name();
            version = changed.version();
        }

        jdbc.sql("""
                INSERT INTO order_outbox (sequence, order_id, customer, occurred_at, kind,
                                          total_cents, previous_status, next_status, order_version)
                VALUES (:sequence, :order, :customer, :at, :kind, :total, :previous, :current, :version)
                """)
                .param("sequence", event.sequence()).param("order", event.orderId())
                .param("customer", customer).param("at", event.occurredAt()).param("kind", event.getKind().name())
                .param("total", total).param("previous", previous, Types.VARCHAR)
                .param("current", current, Types.VARCHAR).param("version", version)
                .update();
    }

    @Override
    public long watermark() {
        return jdbc.sql("SELECT last_sequence FROM event_clock WHERE control_id = 1").query(Long.class).single();
    }

    @Override
    public List<OrderEvent> after(long sequence, String owner, String orderId, int limit) {
        return jdbc.sql("""
                SELECT * FROM order_outbox
                WHERE sequence > :cursor
                  AND (:owner IS NULL OR customer = :owner)
                  AND (:order IS NULL OR order_id = :order)
                ORDER BY sequence
                LIMIT :limit
                """)
                .param("cursor", sequence).param("owner", owner, Types.VARCHAR)
                .param("order", orderId, Types.VARCHAR).param("limit", limit)
                .query(EVENT).list();
    }

    @Override
    public List<OrderEvent> unpublished(int limit) {
        return jdbc.sql("""
                SELECT * FROM order_outbox WHERE published_at IS NULL ORDER BY sequence LIMIT :limit
                """).param("limit", limit).query(EVENT).list();
    }

    @Override
    public void markPublished(long sequence, OffsetDateTime at) {
        jdbc.sql("""
                UPDATE order_outbox SET published_at = :at
                WHERE sequence = :sequence AND published_at IS NULL
                """).param("sequence", sequence).param("at", at).update();
    }
}
