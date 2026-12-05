package vti.dtn.orderservice.client;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * HTTP Interface client gọi API nội bộ {@code /internal/products} của {@code product-service}.
 */
@HttpExchange("/internal/products")
public interface ProductClient {

    /**
     * Lấy thông tin nhiều sản phẩm theo danh sách ID trong một lời gọi HTTP.
     *
     * @param ids danh sách ID sản phẩm cần tra cứu
     * @return danh sách thông tin sản phẩm tìm thấy
     */
    @GetExchange
    List<ProductInfo> findByIds(@RequestParam("id") List<UUID> ids);

    /**
     * Dữ liệu rút gọn của sản phẩm nhận về từ {@code product-service}.
     *
     * @param id       ID sản phẩm
     * @param sku      mã SKU
     * @param name     tên sản phẩm
     * @param price    giá bán (VND)
     * @param category danh mục
     * @param active   trạng thái đang bán
     */
    record ProductInfo(UUID id, String sku, String name, BigDecimal price, String category, boolean active) {
    }
}
