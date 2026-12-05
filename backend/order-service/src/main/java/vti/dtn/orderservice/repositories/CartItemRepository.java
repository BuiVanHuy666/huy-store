package vti.dtn.orderservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import vti.dtn.orderservice.entities.cart.CartItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository thao tác với bảng {@code cart_item}.
 */
public interface CartItemRepository extends JpaRepository<CartItem, UUID> {

    /**
     * Lấy tất cả dòng giỏ hàng của một user theo thứ tự thêm vào tăng dần.
     *
     * @param userId ID của user
     * @return danh sách dòng giỏ hàng
     */
    List<CartItem> findByUserIdOrderByAddedAt(String userId);

    /**
     * Tìm một dòng giỏ hàng theo cặp {@code (userId, productId)}.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm
     * @return {@link Optional} chứa dòng giỏ hàng nếu tồn tại
     */
    Optional<CartItem> findByUserIdAndProductId(String userId, UUID productId);

    /**
     * Xoá một sản phẩm cụ thể khỏi giỏ hàng của user.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm
     */
    void deleteByUserIdAndProductId(String userId, UUID productId);

    /**
     * Xoá toàn bộ các dòng giỏ hàng thuộc về một user.
     *
     * @param userId ID của user
     */
    void deleteByUserId(String userId);
}
