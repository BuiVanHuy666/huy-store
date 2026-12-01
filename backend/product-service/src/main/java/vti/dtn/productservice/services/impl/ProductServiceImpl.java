package vti.dtn.productservice.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.productservice.entities.Product;
import vti.dtn.productservice.repositories.ProductRepository;
import vti.dtn.productservice.requests.ProductRequest;
import vti.dtn.productservice.responses.ProductResponse;
import vti.dtn.productservice.services.ProductService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;

    @Override
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Override
    public ProductResponse find(UUID id) {
        return ProductResponse.from(findProduct(id));
    }

    @Override
    public ProductResponse create(ProductRequest request) {
        ensureSkuAvailable(request.sku());
        Product product = new Product();
        // ID được tạo ở service để client không thể tự chọn khóa chính.
        product.setId(UUID.randomUUID());
        apply(product, request);
        return ProductResponse.from(productRepository.save(product));
    }

    @Override
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = findProduct(id);
        // Cho phép giữ SKU hiện tại, nhưng không dùng SKU của sản phẩm khác.
        if (!product.getSku().equals(request.sku())) {
            ensureSkuAvailable(request.sku());
        }
        apply(product, request);
        return ProductResponse.from(productRepository.save(product));
    }

    @Override
    public void delete(UUID id) {
        productRepository.delete(findProduct(id));
    }

    private Product findProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private void ensureSkuAvailable(String sku) {
        if (productRepository.existsBySku(sku)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        }
    }

    // Chia sẻ logic gán các trường cho cả tạo mới và cập nhật.
    private void apply(Product product, ProductRequest request) {
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setCategory(request.category());
        product.setActive(request.active());
    }
}
