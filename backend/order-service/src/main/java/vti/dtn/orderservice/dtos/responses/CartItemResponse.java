package vti.dtn.orderservice.dtos.responses;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * 1 dong trong gio hang, da ghep ten/gia moi nhat tu product-service.
 *
 * @param available false neu san pham da bi xoa hoac ngung ban (se khong duoc dat hang)
 */
public record CartItemResponse(
        UUID productId,
        String productName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        @Schema(description = "false nếu sản phẩm đã bị xoá hoặc ngừng bán")
        boolean available,
        Instant addedAt
) {
}
