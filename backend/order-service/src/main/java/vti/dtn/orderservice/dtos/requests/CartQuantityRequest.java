package vti.dtn.orderservice.dtos.requests;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Dat lai so luong cua 1 san pham trong gio.
 *
 * @param quantity so luong moi
 */
@Schema(description = "Cập nhật số lượng sản phẩm trong giỏ hàng")
public record CartQuantityRequest(
        @Schema(example = "2", minimum = "1", maximum = "99")
        @NotNull @Min(1) @Max(99) Integer quantity
) {
}
