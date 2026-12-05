package vti.dtn.orderservice.dtos.requests;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Yêu cầu thêm sản phẩm vào giỏ hàng. Nếu sản phẩm đã có trong giỏ thì cộng dồn số lượng.
 *
 * @param productId ID sản phẩm bên {@code product-service}
 * @param quantity  số lượng cần thêm (từ 1 đến 99)
 */
@Schema(description = "Thêm sản phẩm vào giỏ hàng")
public record CartItemRequest(
        @Schema(description = "ID sản phẩm (seed: Chuột không dây)",
                example = "a0000000-0000-4000-8000-000000000002")
        @NotNull UUID productId,

        @Schema(description = "Số lượng cần thêm", example = "1", minimum = "1", maximum = "99")
        @NotNull @Min(1) @Max(99) Integer quantity
) {
}
