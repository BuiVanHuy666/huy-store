package vti.dtn.orderservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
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

    /**
     * Tạo đơn hàng mới ở trạng thái {@code PENDING_PAYMENT} từ toàn bộ giỏ hàng hiện tại, sau đó xoá giỏ.
     *
     * @param userId   ID user từ header {@code X-User-Id}
     * @param username tên hiển thị của user (tuỳ chọn)
     * @return đơn hàng vừa tạo với mã HTTP 201 và header {@code Location}
     */
    @Operation(summary = "Đặt hàng từ giỏ hàng (checkout)",
            description = "Tạo đơn ở trạng thái PENDING_PAYMENT từ toàn bộ giỏ hàng hiện tại, sau đó xoá giỏ.")
    @ApiResponse(responseCode = "201", description = "Đã tạo đơn hàng")
    @ApiResponse(responseCode = "400", description = "Giỏ hàng trống")
    @ApiResponse(responseCode = "404", description = "Có sản phẩm trong giỏ không còn tồn tại")
    @ApiResponse(responseCode = "409", description = "Có sản phẩm trong giỏ đã ngừng bán")
    @PostMapping("/api/orders")
    public ResponseEntity<OrderResponse> checkout(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId,
            @Parameter(description = "Tên hiển thị của user", example = "Huy")
            @RequestHeader(value = UserHeaders.USERNAME, required = false) String username
    ) {
        OrderResponse created = orderService.checkout(userId, UserHeaders.usernameOrDefault(username, userId));
        return ResponseEntity.created(URI.create("/api/orders/" + created.id())).body(created);
    }

    /**
     * Lấy danh sách tối đa 50 đơn hàng mới nhất của user hiện tại.
     *
     * @param userId ID user từ header {@code X-User-Id}
     * @return danh sách đơn hàng sắp xếp giảm dần theo thời gian tạo
     */
    @Operation(summary = "Danh sách đơn hàng của tôi", description = "50 đơn mới nhất.")
    @GetMapping("/api/orders")
    public List<OrderResponse> mine(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId
    ) {
        return orderService.findMyOrders(userId);
    }

    /**
     * Lấy chi tiết một đơn hàng thuộc quyền sở hữu của user hiện tại.
     *
     * @param userId ID user từ header {@code X-User-Id}
     * @param id     ID đơn hàng
     * @return thông tin đơn hàng (ném HTTP 404 nếu không tồn tại hoặc là đơn của user khác)
     */
    @Operation(summary = "Chi tiết 1 đơn hàng của tôi")
    @ApiResponse(responseCode = "200", description = "Đơn hàng")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy (hoặc không phải đơn của bạn)")
    @GetMapping("/api/orders/{id}")
    public OrderResponse get(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId,
            @Parameter(description = "ID đơn hàng của Huy (seed: PENDING_PAYMENT)",
                    example = "b0000000-0000-4000-8000-000000000001")
            @PathVariable UUID id
    ) {
        // Chi tim trong don CUA MINH: don cua nguoi khac -> 404 (khong lo la don do ton tai)
        return orderService.findMyOrder(userId, id);
    }

    /**
     * Gửi yêu cầu thanh toán cho đơn hàng (chuyển từ {@code PENDING_PAYMENT} hoặc {@code PAYMENT_FAILED}
     * sang {@code PAYMENT_PROCESSING}).
     *
     * @param userId ID user từ header {@code X-User-Id}
     * @param id     ID đơn hàng cần thanh toán
     * @return đơn hàng với trạng thái mới và mã HTTP 202
     */
    @Operation(summary = "Yêu cầu thanh toán đơn hàng",
            description = "Chuyển đơn từ PENDING_PAYMENT / PAYMENT_FAILED sang PAYMENT_PROCESSING.")
    @ApiResponse(responseCode = "202", description = "Đã tiếp nhận yêu cầu thanh toán")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy đơn")
    @ApiResponse(responseCode = "409", description = "Trạng thái hiện tại không thể thanh toán")
    @PostMapping("/api/orders/{id}/payment")
    public ResponseEntity<OrderResponse> pay(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId,
            @Parameter(description = "ID đơn hàng đang PENDING_PAYMENT của Huy",
                    example = "b0000000-0000-4000-8000-000000000001")
            @PathVariable UUID id
    ) {
        return ResponseEntity.accepted().body(orderService.requestPayment(id, userId));
    }

    /**
     * Lấy tối đa 100 đơn hàng mới nhất của tất cả user trong hệ thống (dành cho admin).
     * TODO: giới hạn {@code hasRole('ADMIN')} khi tích hợp JWT.
     *
     * @return danh sách đơn hàng mới nhất
     */
    @Tag(name = "Admin - Order", description = "Quản trị đơn hàng")
    @Operation(summary = "100 đơn hàng mới nhất của tất cả user")
    @GetMapping("/api/admin/orders")
    public List<OrderResponse> all() {
        return orderService.findAll();
    }
}
