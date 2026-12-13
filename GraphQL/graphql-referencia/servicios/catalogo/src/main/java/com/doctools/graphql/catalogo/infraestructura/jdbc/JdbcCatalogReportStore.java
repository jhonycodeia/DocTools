package com.doctools.graphql.catalogo.infraestructura.jdbc;

import java.util.List;

import com.doctools.graphql.catalogo.aplicacion.reporte.CatalogReport;
import com.doctools.graphql.catalogo.aplicacion.reporte.CatalogReportStore;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL analítico parametrizado que deja las agregaciones y ventanas en la base de datos. */
@Repository
class JdbcCatalogReportStore implements CatalogReportStore {

    private final JdbcClient jdbc;

    JdbcCatalogReportStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CatalogReport.CategoryReportRow> categories(CatalogReport.Filter filter) {
        return query("""
                SELECT c.id, c.name, COUNT(p.id) AS product_count, COALESCE(SUM(p.stock), 0) AS total_units,
                       COALESCE(SUM(p.price_amount * p.stock), 0) AS stock_value,
                       AVG(p.price_amount) AS average_price
                FROM catalog_category c
                LEFT JOIN catalog_product p ON p.category_id = c.id AND p.currency = :currency
                    AND (:activeOnly = FALSE OR p.status = 'ACTIVE')
                GROUP BY c.id, c.name
                HAVING COUNT(p.id) >= :minimumProducts
                ORDER BY stock_value DESC, c.id
                """, filter).query((row, index) -> new CatalogReport.CategoryReportRow(
                        row.getString("id"), row.getString("name"), row.getLong("product_count"),
                        row.getLong("total_units"), row.getBigDecimal("stock_value"), row.getBigDecimal("average_price")))
                .list();
    }

    @Override
    public List<CatalogReport.InventoryRankRow> inventoryRanking(CatalogReport.Filter filter) {
        return query("""
                WITH eligible AS (
                    SELECT id, category_id, sku, price_amount, stock
                    FROM catalog_product
                    WHERE currency = :currency AND (:activeOnly = FALSE OR status = 'ACTIVE')
                ), category_sizes AS (
                    SELECT category_id, COUNT(*) AS product_count
                    FROM eligible
                    GROUP BY category_id
                    HAVING COUNT(*) >= :minimumProducts
                )
                SELECT p.id, c.name, p.sku, p.price_amount, p.stock,
                       DENSE_RANK() OVER (PARTITION BY p.category_id ORDER BY p.price_amount * p.stock DESC) AS rank_value,
                       p.price_amount > (SELECT AVG(peer.price_amount) FROM eligible peer
                                          WHERE peer.category_id = p.category_id) AS above_average
                FROM eligible p
                JOIN category_sizes sizes ON sizes.category_id = p.category_id
                JOIN catalog_category c ON c.id = p.category_id
                ORDER BY c.id, rank_value, p.id
                """, filter).query((row, index) -> new CatalogReport.InventoryRankRow(
                        row.getString("id"), row.getString("name"), row.getString("sku"), row.getBigDecimal("price_amount"),
                        row.getInt("stock"), row.getLong("rank_value"), row.getBoolean("above_average")))
                .list();
    }

    private JdbcClient.StatementSpec query(String sql, CatalogReport.Filter filter) {
        return jdbc.sql(sql).param("currency", filter.currency().name())
                .param("activeOnly", filter.activeOnly()).param("minimumProducts", filter.minimumProducts());
    }
}
