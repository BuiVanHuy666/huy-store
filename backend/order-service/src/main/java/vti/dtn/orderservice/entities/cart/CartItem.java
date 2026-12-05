package vti.dtn.orderservice.entities.cart;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** 1 dòng = 1 sản phẩm trong giỏ hàng của 1 user. Tên/giá không lưu ở đây mà luôn lấy mới nhất từ product-service. */
@Entity
@Table(name = "cart_item", uniqueConstraints = @UniqueConstraint(
        name = "uq_cart_item_user_product", columnNames = {"user_id", "product_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CartItem {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "added_at", nullable = false, updatable = false)
    private Instant addedAt;

    /**
     * Khởi tạo một dòng giỏ hàng mới với UUID ngẫu nhiên.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm
     * @param quantity  số lượng ban đầu
     */
    public CartItem(String userId, UUID productId, int quantity) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.productId = productId;
        this.quantity = quantity;
    }

    /**
     * Cộng dồn thêm số lượng cho sản phẩm trong giỏ hàng.
     *
     * @param amount số lượng cần cộng thêm
     */
    public void increase(int amount) {
        this.quantity += amount;
    }

    /** Khởi tạo thời điểm {@code addedAt} trước khi lưu bản ghi lần đầu. */
    @PrePersist
    void setAddedAt() {
        if (addedAt == null) {
            addedAt = Instant.now();
        }
    }
}
