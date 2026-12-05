package vti.dtn.productservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vti.dtn.productservice.entities.Product;

import java.util.UUID;

/**
 * Repository thao tác với bảng {@code product}.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    /**
     * Kiểm tra mã SKU đã tồn tại trong bảng {@code product} hay chưa.
     *
     * @param sku mã SKU cần kiểm tra
     * @return {@code true} nếu đã có sản phẩm sử dụng SKU này
     */
    boolean existsBySku(String sku);
}
