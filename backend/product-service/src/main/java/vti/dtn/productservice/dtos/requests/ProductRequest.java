package vti.dtn.productservice.dtos.requests;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request data for creating or updating a product. Prices are in VND and must be whole numbers.
 *
 * @param sku         the unique stock keeping unit
 * @param name        the product name
 * @param description an optional product description
 * @param price       the non-negative price in whole VND
 * @param category    the product category
 * @param active      whether the product is active
 */
@Schema(description = "Thông tin tạo mới hoặc cập nhật sản phẩm")
public record ProductRequest(
        @Schema(description = "Mã SKU duy nhất", example = "KB-99")
        @NotBlank @Size(max = 50) String sku,

        @Schema(description = "Tên sản phẩm", example = "Bàn phím cơ không dây 75%")
        @NotBlank @Size(max = 200) String name,

        @Schema(description = "Mô tả sản phẩm", example = "Hot-swap, 3 chế độ kết nối, pin 4000mAh")
        @Size(max = 1000) String description,

        @Schema(description = "Giá bán (VND, số nguyên không âm)", example = "1590000")
        @NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 0) BigDecimal price,

        @Schema(description = "Danh mục sản phẩm", example = "Phụ kiện")
        @NotBlank @Size(max = 50) String category,

        @Schema(description = "Trạng thái đang bán", example = "true")
        @NotNull Boolean active
) {
}
