package vti.dtn.orderservice.entities.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_item")
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
public class OrderItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    /** Snapshot ten san pham tai thoi diem dat hang (product-service doi ten sau nay khong anh huong don cu). */
    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    /** Snapshot gia tai thoi diem dat hang. */
    @Column(name = "unit_price", nullable = false, precision = 15, scale = 0)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    /**
     * Khởi tạo một {@link OrderItem} mới với UUID ngẫu nhiên từ snapshot thông tin sản phẩm.
     *
     * @param productId   ID sản phẩm
     * @param productName tên sản phẩm tại thời điểm đặt hàng
     * @param unitPrice   đơn giá tại thời điểm đặt hàng
     * @param quantity    số lượng đặt
     * @return instance {@link OrderItem} mới (chưa gắn vào {@link Order})
     */
    public static OrderItem of(UUID productId, String productName, BigDecimal unitPrice, int quantity) {
        return new OrderItem(UUID.randomUUID(), null, productId, productName, unitPrice, quantity);
    }

    /**
     * Tính thành tiền của dòng sản phẩm ({@code unitPrice * quantity}).
     *
     * @return thành tiền bằng VND
     */
    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
