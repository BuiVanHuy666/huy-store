package vti.dtn.orderservice.services.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.orderservice.client.ProductClient;
import vti.dtn.orderservice.client.ProductClient.ProductInfo;
import vti.dtn.orderservice.config.OrderEvent;
import vti.dtn.orderservice.dtos.responses.OrderResponse;
import vti.dtn.orderservice.entities.cart.CartItem;
import vti.dtn.orderservice.entities.order.Order;
import vti.dtn.orderservice.entities.order.OrderStatus;
import vti.dtn.orderservice.messaging.OrderEventPublisher;
import vti.dtn.orderservice.repositories.CartItemRepository;
import vti.dtn.orderservice.repositories.OrderRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {
    private static final String USER = "user-1";
    private static final UUID KEYBOARD_ID = UUID.randomUUID();
    private static final UUID MOUSE_ID = UUID.randomUUID();
    private static final ProductInfo KEYBOARD =
            new ProductInfo(KEYBOARD_ID, "KB-01", "Keyboard", new BigDecimal("1000"), "Accessories", true);
    private static final ProductInfo MOUSE =
            new ProductInfo(MOUSE_ID, "MS-01", "Mouse", new BigDecimal("500"), "Accessories", true);

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductClient productClient;

    @Mock
    private OrderEventPublisher eventPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void checkoutCreatesOrderFromCartAndClearsCart() {
        when(cartItemRepository.findByUserIdOrderByAddedAt(USER)).thenReturn(List.of(
                new CartItem(USER, KEYBOARD_ID, 1), new CartItem(USER, MOUSE_ID, 4)));
        when(productClient.findByIds(anyList())).thenReturn(List.of(KEYBOARD, MOUSE));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.checkout(USER, "Huy");

        assertEquals(new BigDecimal("3000"), response.totalAmount());
        verify(cartItemRepository).deleteByUserId(USER);
        ArgumentCaptor<OrderEvent> captor = ArgumentCaptor.forClass(OrderEvent.class);
        verify(eventPublisher).publish(captor.capture());
        OrderEvent.OrderPlaced placed = (OrderEvent.OrderPlaced) captor.getValue();
        assertEquals(response.id(), placed.orderId());
        assertEquals(new BigDecimal("3000"), placed.totalAmount());
        assertEquals(2, placed.itemCount());
    }

    @Test
    void requestPaymentMovesToProcessingAndPublishesPaymentRequested() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);
        order.setUserId(USER);
        order.setUsername("Huy");
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setTotalAmount(new BigDecimal("5000"));
        when(orderRepository.findByIdAndUserId(orderId, USER)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.requestPayment(orderId, USER);

        assertEquals(OrderStatus.PAYMENT_PROCESSING, response.status());
        ArgumentCaptor<OrderEvent> captor = ArgumentCaptor.forClass(OrderEvent.class);
        verify(eventPublisher).publish(captor.capture());
        OrderEvent.PaymentRequested requested = (OrderEvent.PaymentRequested) captor.getValue();
        assertEquals(orderId, requested.orderId());
        assertEquals(USER, requested.userId());
        assertEquals(new BigDecimal("5000"), requested.amount());
    }

    @Test
    void checkoutFailsWhenCartIsEmpty() {
        when(cartItemRepository.findByUserIdOrderByAddedAt(USER)).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> orderService.checkout(USER, "Huy"));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(cartItemRepository, never()).deleteByUserId(any());
    }

    @Test
    void findMyOrderReturns404ForOtherUsersOrder() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findByIdAndUserId(orderId, USER)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> orderService.findMyOrder(USER, orderId));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
