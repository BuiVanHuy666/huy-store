package vti.dtn.productservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vti.dtn.productservice.dtos.responses.ProductResponse;
import vti.dtn.productservice.services.ProductService;

import java.util.List;
import java.util.UUID;

/**
 * API nội bộ cho các service khác (vd: {@code order-service}) lấy thông tin nhiều sản phẩm trong 1 lần gọi.
 * Không public ra ngoài qua gateway.
 */
@Tag(name = "Internal - Product", description = "API nội bộ cho các service khác tra cứu nhiều sản phẩm")
@RestController
@RequestMapping("/internal/products")
public class InternalProductController {
    private final ProductService productService;

    /**
     * Khởi tạo controller với {@link ProductService}.
     *
     * @param productService service xử lý nghiệp vụ sản phẩm
     */
    public InternalProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Lấy danh sách sản phẩm theo tập ID truyền qua query param (vd: {@code GET /internal/products?id=...&id=...}).
     *
     * @param ids danh sách ID sản phẩm cần tra cứu
     * @return các sản phẩm tìm thấy (ID không tồn tại bị bỏ qua)
     */
    @Operation(summary = "Tra cứu nhiều sản phẩm theo danh sách ID",
            description = "Dùng nội bộ bởi order-service. ID không tồn tại sẽ được bỏ qua.")
    @ApiResponse(responseCode = "200", description = "Danh sách sản phẩm tìm thấy")
    @GetMapping
    public List<ProductResponse> findByIds(
            @Parameter(description = "Danh sách ID sản phẩm",
                    example = "[\"a0000000-0000-4000-8000-000000000001\", \"a0000000-0000-4000-8000-000000000002\"]")
            @RequestParam("id") List<UUID> ids
    ) {
        return productService.findByIds(ids);
    }
}
