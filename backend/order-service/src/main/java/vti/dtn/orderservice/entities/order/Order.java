package vti.dtn.orderservice.entities.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
public class Order {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(nullable = false, length = 100)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 0)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    /** Optimistic lock: 2 request/event cung sua 1 order -> 1 cai bi loi thay vi ghi de am tham. */
    @Version
    private Long version; // null = entity moi -> Spring Data goi persist() thay vi merge()

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("productName ASC")
    private List<OrderItem> items = new ArrayList<>();

    /**
     * Gắn một dòng sản phẩm vào đơn hàng và đồng bộ quan hệ hai chiều.
     *
     * @param item dòng sản phẩm cần thêm
     */
    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
    }

    /**
     * Xoá toàn bộ dòng sản phẩm của đơn hàng ({@code orphanRemoval} sẽ xoá các dòng {@code order_item} trong DB).
     */
    public void clearItems() {
        items.forEach(item -> item.setOrder(null));
        items.clear();
    }

    /**
     * Tính lại {@code totalAmount} từ tổng thành tiền của tất cả dòng sản phẩm trong đơn.
     */
    public void recalculateTotal() {
        totalAmount = items.stream()
                .map(OrderItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Khởi tạo {@code createdAt} và {@code updatedAt} trước khi lưu bản ghi lần đầu. */
    @PrePersist
    void setCreationTimestamps() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    /** Cập nhật lại {@code updatedAt} mỗi khi bản ghi bị thay đổi. */
    @PreUpdate
    void setUpdateTimestamp() {
        updatedAt = Instant.now();
    }

    /** @return false neu khong chuyen duoc (event den tre/trung) -> bo qua, khong nem loi. */
    public boolean moveTo(OrderStatus next, String reason) {
        if (!status.canMoveTo(next)) {
            return false;
        }
        this.status = next;
        this.failureReason = reason;
        this.updatedAt = Instant.now();
        return true;
    }
}
