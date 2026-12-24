package vti.dtn.orderservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import vti.dtn.orderservice.dtos.responses.OrderResponse;
import vti.dtn.orderservice.services.OrderService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Order", description = "Đặt hàng, thanh toán và tra cứu đơn hàng")
@RestController
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @Operation(summary = "Đặt hàng từ giỏ hàng (checkout)",
            description = "Tạo đơn ở trạng thái PENDING_PAYMENT từ toàn bộ giỏ hàng hiện tại, sau đó xoá giỏ.")
    @ApiResponse(responseCode = "201", description = "Đã tạo đơn hàng")
    @ApiResponse(responseCode = "400", description = "Giỏ hàng trống")
    @ApiResponse(responseCode = "404", description = "Có sản phẩm trong giỏ không còn tồn tại")
    @ApiResponse(responseCode = "409", description = "Có sản phẩm trong giỏ đã ngừng bán")
    @PostMapping("/api/orders")
    public ResponseEntity<OrderResponse> checkout(@AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null || username.isBlank()) {
            username = userId;
        }
        OrderResponse created = orderService.checkout(userId, username);
        return ResponseEntity.created(URI.create("/api/orders/" + created.id())).body(created);
    }

    @Operation(summary = "Danh sách đơn hàng của tôi", description = "50 đơn mới nhất.")
    @GetMapping("/api/orders")
    public List<OrderResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return orderService.findMyOrders(jwt.getSubject());
    }

    @Operation(summary = "Chi tiết 1 đơn hàng của tôi")
    @ApiResponse(responseCode = "200", description = "Đơn hàng")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy (hoặc không phải đơn của bạn)")
    @GetMapping("/api/orders/{id}")
    public OrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return orderService.findMyOrder(jwt.getSubject(), id);
    }

    @Operation(summary = "Yêu cầu thanh toán đơn hàng",
            description = "Chuyển đơn từ PENDING_PAYMENT / PAYMENT_FAILED sang PAYMENT_PROCESSING.")
    @ApiResponse(responseCode = "202", description = "Đã tiếp nhận yêu cầu thanh toán")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy đơn")
    @ApiResponse(responseCode = "409", description = "Trạng thái hiện tại không thể thanh toán")
    @PostMapping("/api/orders/{id}/payment")
    public ResponseEntity<OrderResponse> pay(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.accepted().body(orderService.requestPayment(id, jwt.getSubject()));
    }

    @Tag(name = "Admin - Order", description = "Quản trị đơn hàng")
    @Operation(summary = "100 đơn hàng mới nhất của tất cả user")
    @GetMapping("/api/admin/orders")
    public List<OrderResponse> all() {
        return orderService.findAll();
    }
}
