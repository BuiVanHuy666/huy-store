package vti.dtn.productservice.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.productservice.dtos.requests.ProductRequest;
import vti.dtn.productservice.dtos.responses.ProductResponse;
import vti.dtn.productservice.entities.Product;
import vti.dtn.productservice.repositories.ProductRepository;
import vti.dtn.productservice.services.ProductService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;

    /**
     * Lấy toàn bộ sản phẩm trong cơ sở dữ liệu.
     *
     * @return danh sách {@link ProductResponse}
     */
    @Override
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(ProductResponse::from)
                .toList();
    }

    /**
     * Tìm sản phẩm theo ID, ném HTTP 404 nếu không tồn tại.
     *
     * @param id ID sản phẩm
     * @return thông tin sản phẩm
     */
    @Override
    public ProductResponse find(UUID id) {
        return ProductResponse.from(findProduct(id));
    }

    /**
     * Tìm nhiều sản phẩm theo danh sách ID, bỏ qua các ID không tồn tại.
     *
     * @param ids danh sách ID sản phẩm
     * @return danh sách sản phẩm tìm thấy
     */
    @Override
    public List<ProductResponse> findByIds(List<UUID> ids) {
        return productRepository.findAllById(ids).stream()
                .map(ProductResponse::from)
                .toList();
    }

    /**
     * Tạo mới sản phẩm sau khi kiểm tra SKU chưa được sử dụng.
     *
     * @param request dữ liệu sản phẩm mới
     * @return sản phẩm vừa tạo
     */
    @Override
    public ProductResponse create(ProductRequest request) {
        ensureSkuAvailable(request.sku());
        Product product = new Product();
        product.setId(UUID.randomUUID());
        apply(product, request);
        return ProductResponse.from(productRepository.save(product));
    }

    /**
     * Cập nhật sản phẩm theo ID, kiểm tra trùng SKU nếu SKU thay đổi.
     *
     * @param id      ID sản phẩm cần sửa
     * @param request dữ liệu cập nhật
     * @return sản phẩm sau khi lưu
     */
    @Override
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = findProduct(id);
        if (!product.getSku().equals(request.sku())) {
            ensureSkuAvailable(request.sku());
        }
        apply(product, request);
        return ProductResponse.from(productRepository.save(product));
    }

    /**
     * Xoá sản phẩm theo ID, ném HTTP 404 nếu không tồn tại.
     *
     * @param id ID sản phẩm cần xoá
     */
    @Override
    public void delete(UUID id) {
        productRepository.delete(findProduct(id));
    }

    /**
     * Loads a product or raises HTTP 404 when it does not exist.
     *
     * @param id the product ID
     * @return the matching product entity
     */
    private Product findProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    /**
     * Raises HTTP 409 if the SKU is already assigned to a product.
     *
     * @param sku the SKU to check
     */
    private void ensureSkuAvailable(String sku) {
        if (productRepository.existsBySku(sku)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        }
    }

    /**
     * Copies request fields to a product entity for both creation and update.
     *
     * @param product the entity to update
     * @param request the source request data
     */
    private void apply(Product product, ProductRequest request) {
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setCategory(request.category());
        product.setActive(request.active());
    }
}
