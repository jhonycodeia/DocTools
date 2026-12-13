package com.doctools.graphql.catalogo.infraestructura.jdbc;

import java.math.BigDecimal;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.doctools.graphql.catalogo.aplicacion.consulta.CatalogReadStore;
import com.doctools.graphql.catalogo.aplicacion.consulta.ProductQuery;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogWriteStore;
import com.doctools.graphql.catalogo.dominio.Brand;
import com.doctools.graphql.catalogo.dominio.CatalogNode;
import com.doctools.graphql.catalogo.dominio.Category;
import com.doctools.graphql.catalogo.dominio.CurrencyCode;
import com.doctools.graphql.catalogo.dominio.Money;
import com.doctools.graphql.catalogo.dominio.Product;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Adaptador SQL de catálogo. Mantiene las consultas fijas y parametriza todos los datos externos. */
@Repository
class JdbcCatalogStore implements CatalogReadStore, CatalogWriteStore {

    private static final RowMapper<Product> PRODUCT = (row, index) -> readProduct(row);
    private static final RowMapper<Category> CATEGORY = (row, index) -> new Category(
            row.getString("id"), row.getString("name"), row.getString("description"), row.getString("parent_id"));
    private static final RowMapper<Brand> BRAND = (row, index) -> readBrand(row);

    private final JdbcClient jdbc;

    JdbcCatalogStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Product> productById(String id) {
        return jdbc.sql("SELECT * FROM catalog_product WHERE id = :id")
                .param("id", id).query(PRODUCT).optional();
    }

    @Override
    public Optional<Product> productBySku(String sku) {
        return jdbc.sql("SELECT * FROM catalog_product WHERE sku = :sku")
                .param("sku", sku.strip().toUpperCase(Locale.ROOT)).query(PRODUCT).optional();
    }

    @Override
    public Map<String, Product> productsByIds(Collection<String> ids) {
        return byIds("SELECT * FROM catalog_product WHERE id IN (:ids)", ids, PRODUCT, Product::id);
    }

    @Override
    public Map<String, Category> categoriesByIds(Collection<String> ids) {
        return byIds("SELECT * FROM catalog_category WHERE id IN (:ids)", ids, CATEGORY, Category::id);
    }

    @Override
    public Map<String, Brand> brandsByIds(Collection<String> ids) {
        return byIds("SELECT * FROM catalog_brand WHERE id IN (:ids)", ids, BRAND, Brand::id);
    }

    @Override
    public List<Category> categoriesUnder(String parentId) {
        if (parentId == null) {
            return jdbc.sql("SELECT * FROM catalog_category WHERE parent_id IS NULL ORDER BY id")
                    .query(CATEGORY).list();
        }
        return jdbc.sql("SELECT * FROM catalog_category WHERE parent_id = :parentId ORDER BY id")
                .param("parentId", parentId).query(CATEGORY).list();
    }

    @Override
    public Map<String, List<Category>> childrenByParentIds(Collection<String> ids) {
        return grouped("SELECT * FROM catalog_category WHERE parent_id IN (:ids) ORDER BY id",
                ids, "parent_id", CATEGORY);
    }

    @Override
    public Map<String, List<Product>> productsByCategoryIds(Collection<String> ids) {
        return grouped("""
                SELECT * FROM (
                    SELECT p.*, ROW_NUMBER() OVER (PARTITION BY category_id ORDER BY id) AS list_position
                    FROM catalog_product p
                    WHERE category_id IN (:ids)
                ) ranked
                WHERE list_position <= 25
                ORDER BY category_id, list_position
                """, ids, "category_id", PRODUCT);
    }

    @Override
    public Map<String, List<Product>> productsByBrandIds(Collection<String> ids) {
        return grouped("""
                SELECT * FROM (
                    SELECT p.*, ROW_NUMBER() OVER (PARTITION BY brand_id ORDER BY id) AS list_position
                    FROM catalog_product p
                    WHERE brand_id IN (:ids)
                ) ranked
                WHERE list_position <= 25
                ORDER BY brand_id, list_position
                """, ids, "brand_id", PRODUCT);
    }

    @Override
    public Map<String, List<Product>> relatedByProductIds(Collection<String> ids) {
        return grouped("""
                SELECT p.*, link.source_id
                FROM catalog_related_product link
                JOIN catalog_product p ON p.id = link.related_id
                WHERE link.source_id IN (:ids)
                ORDER BY link.source_id, link.list_position, p.id
                """, ids, "source_id", PRODUCT);
    }

    @Override
    public List<CatalogNode> search(String text, int first) {
        List<SearchRow> rows = jdbc.sql("""
                SELECT id, hit_kind FROM (
                    SELECT id, name, 'PRODUCT' AS hit_kind FROM catalog_product
                    WHERE LOWER(name) LIKE :pattern ESCAPE '!' OR LOWER(sku) LIKE :pattern ESCAPE '!'
                    UNION ALL
                    SELECT id, name, 'CATEGORY' FROM catalog_category
                    WHERE LOWER(name) LIKE :pattern ESCAPE '!'
                    UNION ALL
                    SELECT id, name, 'BRAND' FROM catalog_brand
                    WHERE LOWER(name) LIKE :pattern ESCAPE '!'
                ) hits
                ORDER BY LOWER(name), id
                LIMIT :first
                """).param("pattern", pattern(text)).param("first", first)
                .query((row, index) -> new SearchRow(row.getString("id"), SearchKind.valueOf(row.getString("hit_kind"))))
                .list();

        Map<String, CatalogNode> expanded = new LinkedHashMap<>();
        expanded.putAll(productsByIds(idsOf(rows, SearchKind.PRODUCT)));
        expanded.putAll(categoriesByIds(idsOf(rows, SearchKind.CATEGORY)));
        expanded.putAll(brandsByIds(idsOf(rows, SearchKind.BRAND)));
        return rows.stream().map(hit -> expanded.get(hit.id())).filter(java.util.Objects::nonNull).toList();
    }

    @Override
    public List<Product> products(
            ProductQuery.Filter filter, ProductQuery.Order order, ProductQuery.Position after, int limit) {

        Predicates predicates = predicates(filter);
        String orderBy = switch (order) {
            case ID_ASC -> "p.id ASC";
            case PRICE_ASC -> "p.price_amount ASC, p.id ASC";
            case PRICE_DESC -> "p.price_amount DESC, p.id ASC";
            case NAME_ASC -> "p.name ASC, p.id ASC";
        };
        if (after != null) {
            appendCursor(predicates, order, after);
        }
        predicates.parameters().put("limit", limit);

        return jdbc.sql("SELECT p.* FROM catalog_product p WHERE " + predicates.sql()
                + " ORDER BY " + orderBy + " LIMIT :limit")
                .params(predicates.parameters()).query(PRODUCT).list();
    }

    @Override
    public long count(ProductQuery.Filter filter) {
        Predicates predicates = predicates(filter);
        return jdbc.sql("SELECT COUNT(*) FROM catalog_product p WHERE " + predicates.sql())
                .params(predicates.parameters()).query(Long.class).single();
    }

    @Override
    public void insert(Product product) {
        jdbc.sql("""
                INSERT INTO catalog_product (
                    id, sku, name, description, price_amount, currency, weight_grams, warehouse_code,
                    stock, status, version, created_at, tracking_id, category_id, brand_id
                ) VALUES (
                    :id, :sku, :name, :description, :price, :currency, :weightGrams, :warehouseCode,
                    :stock, :status, :version, :createdAt, :trackingId, :categoryId, :brandId
                )
                """)
                .param("id", product.id()).param("sku", product.sku()).param("name", product.name())
                .param("description", product.description()).param("price", product.price().amount())
                .param("currency", product.price().currency().name()).param("weightGrams", product.weightGrams())
                .param("warehouseCode", product.warehouseCode()).param("stock", product.stock())
                .param("status", product.status().name()).param("version", product.version())
                .param("createdAt", product.createdAt()).param("trackingId", product.trackingId())
                .param("categoryId", product.categoryId()).param("brandId", product.brandId()).update();
    }

    @Override
    public boolean update(Product product, long expectedVersion) {
        return jdbc.sql("""
                UPDATE catalog_product
                SET name = :name, description = :description, price_amount = :price, currency = :currency,
                    stock = :stock, status = :status, version = :newVersion
                WHERE id = :id AND version = :expectedVersion
                """)
                .param("name", product.name()).param("description", product.description())
                .param("price", product.price().amount()).param("currency", product.price().currency().name())
                .param("stock", product.stock()).param("status", product.status().name())
                .param("newVersion", product.version()).param("id", product.id())
                .param("expectedVersion", expectedVersion).update() == 1;
    }

    private <T> Map<String, T> byIds(
            String sql, Collection<String> ids, RowMapper<T> mapper, Function<T, String> identifier) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql(sql).param("ids", ids).query(mapper).list().stream()
                .collect(Collectors.toMap(identifier, Function.identity()));
    }

    private <T> Map<String, List<T>> grouped(String sql, Collection<String> ids, String key, RowMapper<T> mapper) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql(sql).param("ids", ids)
                .query((row, index) -> new Keyed<>(row.getString(key), mapper.mapRow(row, index)))
                .list().stream().collect(Collectors.groupingBy(
                        Keyed::key, Collectors.mapping(Keyed::value, Collectors.toList())));
    }

    private static Predicates predicates(ProductQuery.Filter filter) {
        StringBuilder sql = new StringBuilder("1 = 1");
        Map<String, Object> params = new LinkedHashMap<>();
        if (filter.text() != null && !filter.text().isBlank()) {
            sql.append(" AND (LOWER(p.name) LIKE :pattern ESCAPE '!' OR LOWER(p.sku) LIKE :pattern ESCAPE '!')");
            params.put("pattern", pattern(filter.text().strip()));
        }
        add(sql, params, "p.category_id = :categoryId", "categoryId", filter.categoryId());
        add(sql, params, "p.brand_id = :brandId", "brandId", filter.brandId());
        add(sql, params, "p.price_amount >= :minimumPrice", "minimumPrice", filter.minimumPrice());
        add(sql, params, "p.price_amount <= :maximumPrice", "maximumPrice", filter.maximumPrice());
        if (filter.currency() != null) {
            add(sql, params, "p.currency = :currency", "currency", filter.currency().name());
        }
        if (filter.statuses() != null) {
            if (filter.statuses().isEmpty()) {
                sql.append(" AND 1 = 0");
            }
            else {
                add(sql, params, "p.status IN (:statuses)", "statuses",
                        filter.statuses().stream().map(Enum::name).toList());
            }
        }
        if (filter.inStock() != null) {
            add(sql, params, "(p.status = 'ACTIVE' AND p.stock > 0) = :inStock", "inStock", filter.inStock());
        }
        return new Predicates(sql, params);
    }

    private static void appendCursor(Predicates predicates, ProductQuery.Order order, ProductQuery.Position after) {
        String condition = switch (order) {
            case ID_ASC -> "p.id > :cursorId";
            case PRICE_ASC -> "(p.price_amount > :value OR (p.price_amount = :value AND p.id > :cursorId))";
            case PRICE_DESC -> "(p.price_amount < :value OR (p.price_amount = :value AND p.id > :cursorId))";
            case NAME_ASC -> "(p.name > :value OR (p.name = :value AND p.id > :cursorId))";
        };
        predicates.sql().append(" AND ").append(condition);
        predicates.parameters().put("cursorId", after.id());
        if (order != ProductQuery.Order.ID_ASC) {
            Object sortValue = order == ProductQuery.Order.NAME_ASC
                    ? after.sortValue() : new BigDecimal(after.sortValue());
            predicates.parameters().put("value", sortValue);
        }
    }

    private static void add(StringBuilder sql, Map<String, Object> params, String clause, String name, Object value) {
        if (value != null) {
            sql.append(" AND ").append(clause);
            params.put(name, value);
        }
    }

    private static String pattern(String text) {
        String escaped = text.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    private static List<String> idsOf(List<SearchRow> rows, SearchKind kind) {
        return rows.stream().filter(row -> row.kind() == kind).map(SearchRow::id).toList();
    }

    private static Product readProduct(ResultSet row) throws SQLException {
        return new Product(
                row.getString("id"), row.getString("sku"), row.getString("name"), row.getString("description"),
                new Money(row.getBigDecimal("price_amount"), CurrencyCode.valueOf(row.getString("currency"))),
                row.getInt("weight_grams"), row.getString("warehouse_code"), row.getInt("stock"),
                ProductStatus.valueOf(row.getString("status")), row.getLong("version"),
                row.getObject("created_at", OffsetDateTime.class), row.getObject("tracking_id", UUID.class),
                row.getString("category_id"), row.getString("brand_id"));
    }

    private static Brand readBrand(ResultSet row) throws SQLException {
        String website = row.getString("website");
        try {
            return new Brand(row.getString("id"), row.getString("name"),
                    website == null ? null : URI.create(website).toURL());
        }
        catch (IllegalArgumentException | java.net.MalformedURLException invalid) {
            throw new SQLException("URL de marca inválida en el catálogo.", invalid);
        }
    }

    private record Keyed<T>(String key, T value) {
    }

    private record Predicates(StringBuilder sql, Map<String, Object> parameters) {
    }

    private record SearchRow(String id, SearchKind kind) {
    }

    private enum SearchKind { PRODUCT, CATEGORY, BRAND }
}
