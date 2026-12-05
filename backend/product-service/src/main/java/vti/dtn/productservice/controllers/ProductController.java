package vti.dtn.productservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vti.dtn.productservice.dtos.requests.ProductRequest;
import vti.dtn.productservice.dtos.responses.ProductResponse;
import vti.dtn.productservice.services.ProductService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Product", description = "CRUD danh mục sản phẩm")
@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService productService;

    /**
     * Khởi tạo controller với {@link ProductService}.
     *
     * @param productService service xử lý nghiệp vụ sản phẩm
     */
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Trả về toàn bộ danh sách sản phẩm.
     *
     * @return danh sách sản phẩm
     */
    @Operation(summary = "Danh sách tất cả sản phẩm")
    @ApiResponse(responseCode = "200", description = "Danh sách sản phẩm")
    @GetMapping
    public ProductResponse.PageResponse<ProductResponse> getProducts() {
        List<ProductResponse> products = productService.findAll();
        return new ProductResponse.PageResponse<>(products, 0, 10, products.size(), 1);
    }

    /**
     * Trả về thông tin chi tiết của một sản phẩm theo ID.
     *
     * @param id ID sản phẩm
     * @return sản phẩm tương ứng
     */
    @Operation(summary = "Chi tiết 1 sản phẩm theo ID")
    @ApiResponse(responseCode = "200", description = "Thông tin sản phẩm")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm")
    @GetMapping("/{id}")
    public ProductResponse getProduct(
            @Parameter(description = "ID sản phẩm (seed: Bàn phím cơ 87 phím)",
                    example = "a0000000-0000-4000-8000-000000000001")
            @PathVariable UUID id
    ) {
        return productService.find(id);
    }

    /**
     * Tạo mới một sản phẩm và trả về URL tài nguyên mới trong header {@code Location}.
     *
     * @param request dữ liệu sản phẩm đã được validate
     * @return sản phẩm vừa tạo với mã HTTP 201
     */
    @Operation(summary = "Tạo mới sản phẩm")
    @ApiResponse(responseCode = "201", description = "Đã tạo sản phẩm")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "409", description = "SKU đã tồn tại")
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
    }

    /**
     * Thay thế toàn bộ thông tin có thể chỉnh sửa của một sản phẩm.
     *
     * @param id      ID sản phẩm cần cập nhật
     * @param request dữ liệu thay thế đã được validate
     * @return sản phẩm sau khi cập nhật
     */
    @Operation(summary = "Cập nhật thông tin sản phẩm")
    @ApiResponse(responseCode = "200", description = "Đã cập nhật sản phẩm")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm")
    @ApiResponse(responseCode = "409", description = "SKU mới trùng với sản phẩm khác")
    @PutMapping("/{id}")
    public ProductResponse updateProduct(
            @Parameter(description = "ID sản phẩm (seed: Bàn phím cơ 87 phím)",
                    example = "a0000000-0000-4000-8000-000000000001")
            @PathVariable UUID id,
            @Valid @RequestBody ProductRequest request
    ) {
        return productService.update(id, request);
    }

    /**
     * Xoá một sản phẩm khỏi hệ thống.
     *
     * @param id ID sản phẩm cần xoá
     * @return response rỗng với mã HTTP 204
     */
    @Operation(summary = "Xoá sản phẩm")
    @ApiResponse(responseCode = "204", description = "Đã xoá sản phẩm")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @Parameter(description = "ID sản phẩm (seed: Webcam Full HD)",
                    example = "a0000000-0000-4000-8000-000000000008")
            @PathVariable UUID id
    ) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
