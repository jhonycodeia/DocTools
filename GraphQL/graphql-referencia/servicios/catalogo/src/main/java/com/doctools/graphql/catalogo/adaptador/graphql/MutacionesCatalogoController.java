package com.doctools.graphql.catalogo.adaptador.graphql;

import java.math.BigDecimal;
import java.util.List;

import com.doctools.graphql.catalogo.aplicacion.CatalogInputException;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Adjust;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.CatalogMutationPayload;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Create;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.ImportProductsPayload;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.Patch;
import com.doctools.graphql.catalogo.aplicacion.mutacion.CatalogCommands.StockResult;
import com.doctools.graphql.catalogo.aplicacion.mutacion.EjercicioMutacionesCatalogo;
import com.doctools.graphql.catalogo.dominio.CurrencyCode;
import com.doctools.graphql.catalogo.dominio.Money;
import com.doctools.graphql.catalogo.dominio.ProductStatus;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.graphql.data.ArgumentValue;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;

/** Frontera GraphQL para escrituras. Los inputs anidados se validan antes de iniciar la transacción. */
@Controller
public class MutacionesCatalogoController {

    private final EjercicioMutacionesCatalogo mutations;

    public MutacionesCatalogoController(EjercicioMutacionesCatalogo mutations) {
        this.mutations = mutations;
    }

    @MutationMapping
    public CatalogMutationPayload createProduct(@Argument @Valid CreateProductInput input) {
        return mutations.create(input.toCommand());
    }

    @MutationMapping
    public CatalogMutationPayload patchProduct(
            @Argument @NotBlank @Size(max = 64) String id,
            @Argument @PositiveOrZero long expectedVersion,
            @Argument @Valid ProductPatch patch) {
        return mutations.patch(id, expectedVersion, patch.toCommand());
    }

    @MutationMapping
    public StockResult adjustStock(@Argument @Valid AdjustStockInput input) {
        return mutations.adjust(new Adjust(input.productId(), input.expectedVersion(), input.delta()));
    }

    @MutationMapping
    public ImportProductsPayload importProducts(@Argument @Valid ImportProductsInput input) {
        return mutations.importProducts(input.products().stream().map(CreateProductInput::toCommand).toList());
    }

    /** Traduce una carrera de unicidad que haya pasado las validaciones previas sin exponer SQL. */
    @GraphQlExceptionHandler
    public GraphQLError duplicateKey(DuplicateKeyException exception, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment).errorType(ErrorType.BAD_REQUEST)
                .message("Otro cambio ya registró una clave de producto. Verifica el SKU y reintenta.").build();
    }

    /** El contrato de precisión refleja la columna NUMERIC(19,4). */
    public record MoneyInput(
            @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 4) BigDecimal amount,
            @NotNull CurrencyCode currency) {

        Money toMoney() {
            return new Money(amount, currency);
        }
    }

    /** Los productos nuevos registran un peso positivo y existencias no negativas. */
    public record InitialInventoryInput(
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{2,24}") String warehouseCode,
            @PositiveOrZero int units,
            @Positive int weightGrams) {
    }

    /** El alta reúne validaciones de texto, valores monetarios y un objeto de inventario. */
    public record CreateProductInput(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{3,32}") String sku,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description,
            @NotBlank @Size(max = 64) String categoryId,
            @Size(max = 64) String brandId,
            @NotNull @Valid MoneyInput price,
            @NotNull @Valid InitialInventoryInput inventory,
            @NotNull ProductStatus status) {

        Create toCommand() {
            return new Create(sku, name, description, categoryId, brandId, price.toMoney(),
                    inventory.warehouseCode(), inventory.units(), inventory.weightGrams(), status);
        }
    }

    /** La descripción distingue null de ausencia mediante ArgumentValue, incluso dentro del input. */
    public record ProductPatch(
            @Size(max = 120) @Pattern(regexp = "(?s).*\\S.*") String name,
            ArgumentValue<String> description,
            @Valid MoneyInput price,
            ProductStatus status) {

        Patch toCommand() {
            if (description.value() != null && description.value().length() > 500) {
                throw new CatalogInputException("La descripción admite hasta 500 caracteres.");
            }
            return new Patch(name, !description.isOmitted(), description.value(),
                    price == null ? null : price.toMoney(), status);
        }
    }

    /** Limita el rango de la versión a números no negativos. */
    public record AdjustStockInput(@NotBlank @Size(max = 64) String productId, @PositiveOrZero long expectedVersion,
            int delta) {
    }

    /** Valida cada elemento del lote y limita el tamaño de la transacción. */
    public record ImportProductsInput(@NotNull @Size(min = 1, max = 10) List<@Valid CreateProductInput> products) {
    }
}
