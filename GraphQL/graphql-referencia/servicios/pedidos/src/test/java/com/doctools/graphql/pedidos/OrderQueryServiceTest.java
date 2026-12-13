package com.doctools.graphql.pedidos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.OrderFilter;
import com.doctools.graphql.pedidos.aplicacion.ConsultasPedido.Viewer;
import com.doctools.graphql.pedidos.aplicacion.OrderQueryService;
import com.doctools.graphql.pedidos.aplicacion.PedidosStore;
import com.doctools.graphql.pedidos.dominio.Order;
import com.doctools.graphql.pedidos.dominio.OrderLine;
import com.doctools.graphql.pedidos.dominio.OrderStatus;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderQueryServiceTest {

    @Mock PedidosStore store;

    @Test
    void limitaLaPaginaYFiltraPorCliente() {
        new OrderQueryService(store).orders(new Viewer("ana", false), null, 700);

        verify(store).findAll("ana", OrderFilter.defaults(), 100);
    }

    @Test
    void cargaLosDetallesDeVariosPedidosConUnaSolaLectura() {
        var first = new Order("o-1", "ana", OrderStatus.PLACED, 0, null, null, 100, "COP");
        var second = new Order("o-2", "ana", OrderStatus.PAID, 1, null, null, 0, "COP");
        var line = new OrderLine("p-1", 100, 1, "BOG-01");
        when(store.findLines(List.of("o-1", "o-2"))).thenReturn(Map.of("o-1", List.of(line)));

        var result = new OrderQueryService(store).lines(List.of(first, second));

        assertThat(result).containsExactlyInAnyOrderEntriesOf(Map.of(first, List.of(line), second, List.of()));
    }
}
