package vti.dtn.productservice.dtos.responses;

import io.swagger.v3.oas.annotations.media.Schema;
import vti.dtn.productservice.entities.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Thông tin sản phẩm trả về cho client.
 *
 * @param id          ID sản phẩm
 * @param sku         mã SKU duy nhất
 * @param name        tên sản phẩm
 * @param description mô tả sản phẩm
 * @param price       giá bán (VND)
 * @param category    danh mục
 * @param active      trạng thái đang bán
 */
@Schema(description = "Thông tin chi tiết sản phẩm")
public record ProductResponse(
        @Schema(example = "a0000000-0000-4000-8000-000000000001")
        UUID id,
        @Schema(example = "KB-01")
        String sku,
        @Schema(example = "Bàn phím cơ 87 phím")
        String name,
        @Schema(example = "Switch brown, kết nối USB-C")
        String description,
        @Schema(example = "1290000")
        BigDecimal price,
        @Schema(example = "Phụ kiện")
        String category,
        @Schema(example = "true")
        boolean active
) {

    /**
     * Chuyển đổi entity {@link Product} sang {@link ProductResponse}.
     *
     * @param p entity sản phẩm cần chuyển đổi
     * @return DTO tương ứng
     */
    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getSku(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getCategory(),
                p.isActive()
        );
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
