package com.doctools.graphql.pedidos.aplicacion;

import com.doctools.graphql.pedidos.aplicacion.PedidosStore.CheckoutClaim;
import java.util.Optional;

/** Caché de claves exitosas. La restricción única de la base de datos resuelve las carreras. */
public interface CheckoutClaimCache {

    Optional<CheckoutClaim> get(String customer, String key);

    void put(String customer, String key, CheckoutClaim claim);
}
