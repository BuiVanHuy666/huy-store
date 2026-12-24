package vti.dtn.orderservice.services.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.orderservice.client.ProductClient;
import vti.dtn.orderservice.config.OrderEvent;
import vti.dtn.orderservice.dtos.responses.OrderResponse;
import vti.dtn.orderservice.entities.cart.CartItem;
import vti.dtn.orderservice.entities.order.Order;
import vti.dtn.orderservice.entities.order.OrderItem;
import vti.dtn.orderservice.entities.order.OrderStatus;
import vti.dtn.orderservice.messaging.OrderEventPublisher;
import vti.dtn.orderservice.repositories.CartItemRepository;
import vti.dtn.orderservice.repositories.OrderRepository;
import vti.dtn.orderservice.services.CartService;
import vti.dtn.orderservice.services.OrderService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final ProductClient productClient;
    private final OrderRepository orderRepository;
    private final OrderEventPublisher events;
    private final CartItemRepository cartItemRepository;
    private final Counter ordersPlaced;

    @Autowired
    public OrderServiceImpl(
            ProductClient productClient,
            OrderRepository orderRepository,
            OrderEventPublisher events,
            CartItemRepository cartItemRepository,
            @Autowired(required = false) MeterRegistry metrics) {
        this.productClient = productClient;
        this.orderRepository = orderRepository;
        this.events = events;
        this.cartItemRepository = cartItemRepository;
        this.ordersPlaced = metrics == null
                ? null
                : Counter.builder("microshop.orders.placed").description("So don hang da dat").register(metrics);
    }


    /**
     * Chuyển toàn bộ giỏ hàng của user thành một đơn hàng ở trạng thái {@code PENDING_PAYMENT},
     * lưu snapshot tên/giá sản phẩm từ {@code product-service} và xoá giỏ hàng trong cùng transaction.
     *
     * @param userId   ID của user
     * @param username tên hiển thị của user
     * @return đơn hàng vừa tạo
     */
    @Override
    @Transactional
    public OrderResponse checkout(String userId, String username) {
        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderByAddedAt(userId);
        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        }
        List<UUID> productIds = cartItems.stream().map(CartItem::getProductId).toList();
        Map<UUID, ProductClient.ProductInfo> products = productClient.findByIds(productIds).stream()
                .collect(Collectors.toMap(ProductClient.ProductInfo::id, Function.identity(), (a, b) -> a));

        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setUserId(userId);
        order.setUsername(username);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        cartItems.forEach(cartItem -> {
            ProductClient.ProductInfo product = products.get(cartItem.getProductId());
            if (product == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found: " + cartItem.getProductId());
            }
            if (!product.active()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Product is not available: " + cartItem.getProductId());
            }
            order.addItem(OrderItem.of(product.id(), product.name(), product.price(), cartItem.getQuantity()));
        });
        order.recalculateTotal();
        Order saved = orderRepository.save(order);

        // Cung transaction voi viec luu order: tao don loi thi gio hang van con nguyen.
        cartItemRepository.deleteByUserId(userId);
        if (ordersPlaced != null) {
            ordersPlaced.increment();
        }
        events.publish(new OrderEvent.OrderPlaced(
                UUID.randomUUID(), saved.getId(), userId, username,
                saved.getTotalAmount(), saved.getItems().size(), Instant.now()));
        return OrderResponse.from(saved);
    }

    /**
     * Lấy tối đa 50 đơn hàng mới nhất của user hiện tại.
     *
     * @param userId ID của user
     * @return danh sách đơn hàng giảm dần theo thời gian tạo
     */
    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> findMyOrders(String userId) {
        return orderRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    /**
     * Tìm chi tiết một đơn hàng thuộc sở hữu của user hiện tại.
     *
     * @param userId  ID của user
     * @param orderId ID đơn hàng
     * @return thông tin đơn hàng
     */
    @Override
    @Transactional(readOnly = true)
    public OrderResponse findMyOrder(String userId, UUID orderId) {
        // Chi tim trong don CUA MINH: don cua nguoi khac -> 404 (khong lo la don do ton tai)
        return OrderResponse.from(findOwnedOrder(userId, orderId));
    }

    /**
     * Chuyển trạng thái đơn hàng sang {@code PAYMENT_PROCESSING} nếu hợp lệ theo state machine {@link OrderStatus}.
     *
     * @param orderId ID đơn hàng
     * @param userId  ID của user sở hữu đơn
     * @return đơn hàng sau khi cập nhật trạng thái
     */
    @Override
    @Transactional
    public OrderResponse requestPayment(UUID orderId, String userId) {
        Order order = findOwnedOrder(userId, orderId);
        if (!order.getStatus().canMoveTo(OrderStatus.PAYMENT_PROCESSING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot request payment for order in status " + order.getStatus());
        }
        order.setStatus(OrderStatus.PAYMENT_PROCESSING);
        order.setFailureReason(null);
        Order saved = orderRepository.save(order);
        events.publish(new OrderEvent.PaymentRequested(
                UUID.randomUUID(), saved.getId(), userId,
                saved.getTotalAmount(), Instant.now()));
        return OrderResponse.from(saved);
    }

    /**
     * Lấy tối đa 100 đơn hàng mới nhất của toàn bộ hệ thống.
     *
     * @return danh sách đơn hàng mới nhất
     */
    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return orderRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(OrderResponse::from)
                .toList();
    }

    /**
     * Tải đơn hàng theo {@code orderId} và {@code userId}, ném HTTP 404 nếu không tìm thấy.
     *
     * @param userId  ID của user
     * @param orderId ID đơn hàng
     * @return entity {@link Order}
     */
    private Order findOwnedOrder(String userId, UUID orderId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order " + orderId + " not found"));
    }

    @Override
    @Transactional
    public void markPaid(UUID orderId, BigDecimal amount) {
        orderRepository.findById(orderId).ifPresent(order -> {
            if (order.moveTo(OrderStatus.PAID, null)) {
                log.info("Order {} PAID", orderId);
                events.publish(new OrderEvent.OrderPaid(UUID.randomUUID(), orderId, order.getUserId(),
                        order.getUsername(), amount, Instant.now()));
            } else {
                log.warn("Ignore PaymentSucceeded for order {} in status {}", orderId, order.getStatus());
            }
        });
    }

    @Override
    @Transactional
    public void markPaymentFailed(UUID orderId, String reason) {
        orderRepository.findById(orderId).ifPresent(order -> {
            if (order.moveTo(OrderStatus.PAYMENT_FAILED, reason)) {
                log.info("Order {} PAYMENT_FAILED: {}", orderId, reason);
                events.publish(new OrderEvent.OrderPaymentFailed(UUID.randomUUID(), orderId, order.getUserId(),
                        order.getUsername(), reason, Instant.now()));
            } else {
                log.warn("Ignore PaymentFailed for order {} in status {}", orderId, order.getStatus());
            }
        });
    }
}
