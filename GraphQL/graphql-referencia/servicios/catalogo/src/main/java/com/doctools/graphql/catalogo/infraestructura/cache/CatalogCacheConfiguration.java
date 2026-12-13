package com.doctools.graphql.catalogo.infraestructura.cache;

import com.doctools.graphql.catalogo.aplicacion.consulta.EjercicioConsultaCatalogo;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.ProductUpdated;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.plataforma.infraestructura.cache.CacheDatos;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Define el tipo serializado en Redis y sincroniza la invalidación con el commit de H2. */
@Configuration(proxyBeanMethods = false)
public class CatalogCacheConfiguration {

    private final CacheManager cacheManager;

    public CatalogCacheConfiguration(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Bean
    static CacheDatos cacheProductos() {
        return new CacheDatos(EjercicioConsultaCatalogo.PRODUCT_CACHE, Product.class);
    }

    /** Los rollbacks no tocan el caché. La eliminación solo afecta el producto modificado. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evictAfterCommit(ProductUpdated event) {
        Cache cache = cacheManager.getCache(EjercicioConsultaCatalogo.PRODUCT_CACHE);
        if (cache != null) {
            cache.evict(event.id());
        }
    }
}
