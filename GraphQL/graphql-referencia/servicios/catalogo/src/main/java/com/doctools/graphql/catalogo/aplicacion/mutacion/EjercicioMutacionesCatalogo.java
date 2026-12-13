package com.doctools.graphql.catalogo.aplicacion.mutacion;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.doctools.graphql.catalogo.aplicacion.consulta.CatalogReadStore;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Adjust;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.CatalogMutationPayload;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.CatalogProblem;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.CatalogProblemCode;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Create;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.ImportProductsPayload;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Patch;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.ProductUpdated;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.StockAdjusted;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.StockResult;
import com.doctools.graphql.catalogo.dominio.Product;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa altas, cambios parciales, lotes atómicos y ajustes optimistas por versión. */
@Service
public class EjercicioMutacionesCatalogo {

    private final CatalogReadStore reads;
    private final CatalogWriteStore writes;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public EjercicioMutacionesCatalogo(
            CatalogReadStore reads, CatalogWriteStore writes, ApplicationEventPublisher events, Clock clock) {
        this.reads = reads;
        this.writes = writes;
        this.events = events;
        this.clock = clock;
    }

    /** El alta individual y el lote comparten las mismas reglas de preparación y persistencia. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CatalogMutationPayload create(Create command) {
        ImportProductsPayload imported = prepareAndInsert(List.of(command));
        if (imported.products().isEmpty()) {
            return CatalogMutationPayload.rejected(imported.problems().getFirst());
        }
        return CatalogMutationPayload.success(imported.products().getFirst());
    }

    /** Las restricciones de base de datos también participan en la transacción del lote completo. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ImportProductsPayload importProducts(List<Create> commands) {
        return prepareAndInsert(commands);
    }

    /** Interpreta la presencia de description antes de guardar una nueva versión. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CatalogMutationPayload patch(String id, long expectedVersion, Patch patch) {
        Product current = reads.productById(id).orElse(null);
        CatalogProblem problem = checkVersion(current, expectedVersion);
        if (problem != null) {
            return CatalogMutationPayload.rejected(problem);
        }
        Product updated = new Product(
                current.id(), current.sku(), patch.name() == null ? current.name() : patch.name().strip(),
                patch.descriptionPresent() ? patch.description() : current.description(),
                patch.price() == null ? current.price() : patch.price(),
                current.weightGrams(), current.warehouseCode(), current.stock(),
                patch.status() == null ? current.status() : patch.status(),
                expectedVersion + 1, current.createdAt(), current.trackingId(), current.categoryId(), current.brandId());
        CatalogProblem conflict = save(updated, expectedVersion);
        return conflict == null ? CatalogMutationPayload.success(updated) : CatalogMutationPayload.rejected(conflict);
    }

    /** Evita que dos solicitudes consuman el mismo saldo publicado o que el saldo quede negativo. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public StockResult adjust(Adjust command) {
        Product current = reads.productById(command.productId()).orElse(null);
        CatalogProblem problem = checkVersion(current, command.expectedVersion());
        if (problem != null) {
            return problem;
        }

        long stock = (long) current.stock() + command.delta();
        if (command.delta() == 0 || stock < 0 || stock > Integer.MAX_VALUE) {
            return new CatalogProblem(CatalogProblemCode.INVALID_STOCK, "El cambio genera existencias inválidas.");
        }
        Product updated = new Product(
                current.id(), current.sku(), current.name(), current.description(), current.price(),
                current.weightGrams(), current.warehouseCode(), (int) stock, current.status(), current.version() + 1,
                current.createdAt(), current.trackingId(), current.categoryId(), current.brandId());
        CatalogProblem conflict = save(updated, command.expectedVersion());
        return conflict == null ? new StockAdjusted(current.stock(), updated.stock(), updated) : conflict;
    }

    private ImportProductsPayload prepareAndInsert(List<Create> commands) {
        Set<String> distinctSkus = new HashSet<>();
        List<Product> products = new ArrayList<>(commands.size());

        for (Create command : commands) {
            String sku = command.sku().strip().toUpperCase(Locale.ROOT);
            CatalogProblem problem = checkReferences(command, sku, distinctSkus);
            if (problem != null) {
                return new ImportProductsPayload(List.of(), List.of(problem));
            }
            UUID trackingId = UUID.randomUUID();
            products.add(new Product(
                    "p-" + trackingId, sku, command.name().strip(), command.description(), command.price(),
                    command.weightGrams(), command.warehouseCode().strip(), command.stock(), command.status(),
                    0, OffsetDateTime.now(clock), trackingId, command.categoryId(), command.brandId()));
        }

        products.forEach(writes::insert);
        return new ImportProductsPayload(List.copyOf(products), List.of());
    }

    private CatalogProblem checkReferences(Create command, String sku, Set<String> distinctSkus) {
        if (!distinctSkus.add(sku) || reads.productBySku(sku).isPresent()) {
            return new CatalogProblem(CatalogProblemCode.DUPLICATE_SKU, "El SKU ya está registrado: " + sku);
        }
        if (!reads.categoriesByIds(List.of(command.categoryId())).containsKey(command.categoryId())) {
            return new CatalogProblem(CatalogProblemCode.UNKNOWN_CATEGORY, "La categoría no existe.");
        }
        if (command.brandId() != null && !reads.brandsByIds(List.of(command.brandId())).containsKey(command.brandId())) {
            return new CatalogProblem(CatalogProblemCode.UNKNOWN_BRAND, "La marca no existe.");
        }
        return null;
    }

    private CatalogProblem save(Product updated, long expectedVersion) {
        if (!writes.update(updated, expectedVersion)) {
            Product current = reads.productById(updated.id()).orElse(null);
            return current == null
                    ? checkVersion(null, expectedVersion)
                    : new CatalogProblem(CatalogProblemCode.VERSION_CONFLICT,
                            "La versión del producto cambió. Lee el producto y reintenta.", current.version());
        }
        events.publishEvent(new ProductUpdated(updated.id()));
        return null;
    }

    private CatalogProblem checkVersion(Product current, long expectedVersion) {
        if (current == null) {
            return new CatalogProblem(CatalogProblemCode.NOT_FOUND, "El producto no existe.");
        }
        if (current.version() != expectedVersion) {
            return new CatalogProblem(
                    CatalogProblemCode.VERSION_CONFLICT,
                    "La versión del producto cambió. Lee el producto y reintenta.",
                    current.version());
        }
        return null;
    }
}
