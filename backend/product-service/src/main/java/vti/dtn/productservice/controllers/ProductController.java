package vti.dtn.productservice.controllers;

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

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /** Returns all products. */
    @GetMapping
    public List<ProductResponse> getProducts() {
        return productService.findAll();
    }

    /**
     * Returns the product with the given ID.
     *
     * @param id the product ID
     * @return the matching product
     */
    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable UUID id) {
        return productService.find(id);
    }

    /**
     * Creates a product and returns its resource URL in the {@code Location} header.
     *
     * @param request the validated product data
     * @return the created product with HTTP status 201
     */
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
    }

    /**
     * Replaces all editable fields of a product.
     *
     * @param id the product ID
     * @param request the validated replacement data
     * @return the updated product
     */
    @PutMapping("/{id}")
    public ProductResponse updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductRequest request
    ) {
        return productService.update(id, request);
    }

    /**
     * Deletes a product.
     *
     * @param id the product ID
     * @return an empty response with HTTP status 204
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
