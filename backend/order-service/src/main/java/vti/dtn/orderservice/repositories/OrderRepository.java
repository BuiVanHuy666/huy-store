package vti.dtn.orderservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import vti.dtn.orderservice.entities.order.Order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository thao tác với bảng {@code orders}.
 */
public interface OrderRepository extends JpaRepository<Order, UUID> {

    /**
     * Lấy tối đa 50 đơn hàng mới nhất của một user, sắp xếp giảm dần theo {@code createdAt}.
     *
     * @param userId ID của user
     * @return danh sách đơn hàng của user
     */
    List<Order> findTop50ByUserIdOrderByCreatedAtDesc(String userId);

    /**
     * Tìm đơn hàng theo ID và kiểm tra đồng thời thuộc quyền sở hữu của {@code userId}.
     *
     * @param id     ID đơn hàng
     * @param userId ID của user
     * @return {@link Optional} chứa đơn hàng nếu khớp
     */
    Optional<Order> findByIdAndUserId(UUID id, String userId);

    /**
     * Lấy tối đa 100 đơn hàng mới nhất trong toàn hệ thống (dành cho admin).
     *
     * @return danh sách đơn hàng giảm dần theo {@code createdAt}
     */
    List<Order> findTop100ByOrderByCreatedAtDesc();
}
