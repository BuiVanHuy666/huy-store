package vti.dtn.productservice.services.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.productservice.entities.Product;
import vti.dtn.productservice.repositories.ProductRepository;
import vti.dtn.productservice.requests.ProductRequest;
import vti.dtn.productservice.responses.ProductResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product product;
    private ProductRequest request;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(UUID.randomUUID());
        product.setSku("KB-01");
        product.setName("Mechanical keyboard");
        product.setPrice(new BigDecimal("1290000"));
        product.setCategory("Accessories");
        product.setActive(true);

        request = new ProductRequest(
                "KB-01",
                "Mechanical keyboard",
                null,
                new BigDecimal("1290000"),
                "Accessories",
                true
        );
    }

    @Test
    void findAllReturnsProductResponses() {
        when(productRepository.findAll()).thenReturn(List.of(product));

        List<ProductResponse> results = productService.findAll();

        assertEquals(1, results.size());
        assertEquals(product.getId(), results.get(0).id());
    }

    @Test
    void createPersistsAndReturnsProduct() {
        when(productRepository.existsBySku(request.sku())).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse result = productService.create(request);

        assertEquals(request.sku(), result.sku());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createRejectsDuplicateSku() {
        when(productRepository.existsBySku(request.sku())).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.create(request)
        );

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void updateChangesExistingProduct() {
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        ProductResponse result = productService.update(product.getId(), request);

        assertEquals(request.name(), result.name());
        verify(productRepository).save(product);
    }

    @Test
    void deleteRemovesExistingProduct() {
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));

        productService.delete(product.getId());

        verify(productRepository).delete(product);
    }

    @Test
    void findMissingProductReturnsNotFound() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.find(id)
        );

        assertEquals(404, exception.getStatusCode().value());
    }
}
