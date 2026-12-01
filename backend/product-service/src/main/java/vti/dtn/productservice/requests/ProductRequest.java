package vti.dtn.productservice.requests;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Dữ liệu tạo/cập nhật sản phẩm; giá tính bằng VND, không có phần thập phân. */
public record ProductRequest(
        @NotBlank @Size(max = 50) String sku,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description,
        @NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 0) BigDecimal price,
        @NotBlank @Size(max = 50) String category,
        @NotNull Boolean active
) {
}
