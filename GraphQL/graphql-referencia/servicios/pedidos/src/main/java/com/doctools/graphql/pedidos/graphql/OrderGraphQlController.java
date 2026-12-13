package com.doctools.graphql.pedidos.graphql;

import com.doctools.graphql.pedidos.aplicacion.CheckoutService;
import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.ChangeOrderStatusInput;
import com.doctools.graphql.pedidos.aplicacion.ComandosPedido.CheckoutInput;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderEventFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderSalesRow;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.SalesReportFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.Viewer;
import com.doctools.graphql.pedidos.aplicacion.OrderEventService;
import com.doctools.graphql.pedidos.aplicacion.OrderQueryService;
import com.doctools.graphql.pedidos.aplicacion.OrderStatusService;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.ChangeOrderStatusResult;
import com.doctools.graphql.pedidos.aplicacion.ResultadosPedido.CheckoutResult;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderEvent;
import com.doctools.graphql.pedidos.dominio.OrderEvent.OrderStatusChanged;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

/** Adapta SDL y autenticación a los ejercicios de consultas, comandos y suscripciones. */
@Controller
public class OrderGraphQlController {

    private final OrderQueryService queries;
    private final CheckoutService checkout;
    private final OrderStatusService status;
    private final OrderEventService events;

    public OrderGraphQlController(OrderQueryService queries, CheckoutService checkout,
                                  OrderStatusService status, OrderEventService events) {
        this.queries = queries;
        this.checkout = checkout;
        this.status = status;
        this.events = events;
    }

    @QueryMapping
    public Order order(@Argument String id, Principal principal) {
        return queries.order(viewer(principal), id);
    }

    @QueryMapping
    public List<Order> orders(@Argument OrderFilter filter, @Argument Integer limit, Principal principal) {
        return queries.orders(viewer(principal), filter, limit);
    }

    @QueryMapping
    public List<OrderSalesRow> orderSalesReport(@Argument @Valid SalesReportFilter filter) {
        return queries.salesReport(filter);
    }

    @MutationMapping
    public CheckoutResult checkout(@Argument @Valid CheckoutInput input, Principal principal) {
        return checkout.checkout(viewer(principal).name(), input);
    }

    @MutationMapping
    public ChangeOrderStatusResult changeOrderStatus(@Argument @Valid ChangeOrderStatusInput input) {
        return status.change(input);
    }

    @BatchMapping(typeName = "Order", field = "lines", maxBatchSize = 100)
    public Map<Order, List<OrderLine>> lines(List<Order> orders) {
        return queries.lines(orders);
    }

    @SubscriptionMapping
    public Flux<OrderEvent> orderEvents(@Argument @Valid OrderEventFilter filter, Principal principal) {
        return events.events(viewer(principal), filter);
    }

    @SubscriptionMapping
    public Flux<OrderStatusChanged> orderStatusChanged(@Argument String orderId, @Argument Long afterSequence,
                                                       Principal principal) {
        return events.statusChanged(viewer(principal), orderId, afterSequence);
    }

    private static Viewer viewer(Principal principal) {
        if (!(principal instanceof Authentication authenticated) || !authenticated.isAuthenticated()) {
            throw new AccessDeniedException("Se requiere un usuario de la tienda.");
        }
        boolean admin = authenticated.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return new Viewer(authenticated.getName(), admin);
    }
}
