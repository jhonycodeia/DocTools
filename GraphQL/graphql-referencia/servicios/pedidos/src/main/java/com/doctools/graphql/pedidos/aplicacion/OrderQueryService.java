package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderSalesRow;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.SalesReportFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.Viewer;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** Ejercicios de consultas por propietario, cargas agrupadas y reportes administrativos. */
@Service
public class OrderQueryService {

    private final PedidosStore store;

    public OrderQueryService(PedidosStore store) {
        this.store = store;
    }

    public Order order(Viewer viewer, String id) {
        return store.find(id, viewer.ownerFilter()).orElse(null);
    }

    public List<Order> orders(Viewer viewer, OrderFilter filter, Integer limit) {
        OrderFilter criteria = filter == null ? OrderFilter.defaults() : filter;
        return store.findAll(viewer.ownerFilter(), criteria, Math.clamp(limit == null ? 20 : limit, 1, 100));
    }

    public Map<Order, List<OrderLine>> lines(List<Order> orders) {
        Map<String, List<OrderLine>> lines = store.findLines(orders.stream().map(Order::id).distinct().toList());
        Map<Order, List<OrderLine>> result = new LinkedHashMap<>();
        for (Order order : orders) {
            result.put(order, lines.getOrDefault(order.id(), List.of()));
        }
        return result;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<OrderSalesRow> salesReport(SalesReportFilter filter) {
        var criteria = filter == null ? new SalesReportFilter(null, 20) : filter;
        return store.salesReport(criteria.createdSince(), criteria.limit() == null ? 20 : criteria.limit());
    }
}
