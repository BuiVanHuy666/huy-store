package vti.dtn.productservice.dtos.requests;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request data for creating or updating a product. Prices are in VND and must be whole numbers.
 *
 * @param sku the unique stock keeping unit
 * @param name the product name
 * @param description an optional product description
 * @param price the non-negative price in whole VND
 * @param category the product category
 * @param active whether the product is active
 */
public record ProductRequest(
        @NotBlank @Size(max = 50) String sku,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description,
        @NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 0) BigDecimal price,
        @NotBlank @Size(max = 50) String category,
        @NotNull Boolean active
) {
}
