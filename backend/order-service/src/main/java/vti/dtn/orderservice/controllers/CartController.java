package vti.dtn.orderservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vti.dtn.orderservice.dtos.requests.CartItemRequest;
import vti.dtn.orderservice.dtos.requests.CartQuantityRequest;
import vti.dtn.orderservice.dtos.responses.CartResponse;
import vti.dtn.orderservice.services.CartService;

import java.util.UUID;

@Tag(name = "Cart", description = "Giỏ hàng của user hiện tại")
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    /**
     * Xem toàn bộ giỏ hàng hiện tại của user, kèm tên và giá mới nhất từ {@code product-service}.
     *
     * @param userId ID user từ header {@code X-User-Id}
     * @return giỏ hàng hiện tại và tổng tiền
     */
    @Operation(summary = "Xem giỏ hàng", description = "Tên/giá sản phẩm được lấy mới nhất từ product-service.")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng hiện tại")
    @GetMapping
    public CartResponse view(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId
    ) {
        return cartService.view(userId);
    }

    /**
     * Thêm một sản phẩm vào giỏ hàng; nếu sản phẩm đã có trong giỏ thì cộng dồn số lượng.
     *
     * @param userId  ID user từ header {@code X-User-Id}
     * @param request ID sản phẩm và số lượng cần thêm
     * @return giỏ hàng sau khi cập nhật
     */
    @Operation(summary = "Thêm sản phẩm vào giỏ", description = "Nếu sản phẩm đã có trong giỏ thì cộng dồn số lượng.")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng sau khi thêm")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc vượt quá 99 sản phẩm")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không tồn tại")
    @ApiResponse(responseCode = "409", description = "Sản phẩm đã ngừng bán")
    @PostMapping("/items")
    public CartResponse addItem(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId,
            @Valid @RequestBody CartItemRequest request
    ) {
        return cartService.addItem(userId, request);
    }

    /**
     * Đặt lại số lượng của một sản phẩm đang có trong giỏ hàng.
     *
     * @param userId    ID user từ header {@code X-User-Id}
     * @param productId ID sản phẩm trong giỏ
     * @param request   số lượng mới (từ 1 đến 99)
     * @return giỏ hàng sau khi cập nhật
     */
    @Operation(summary = "Cập nhật số lượng sản phẩm trong giỏ")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng sau khi cập nhật")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không có trong giỏ")
    @PutMapping("/items/{productId}")
    public CartResponse updateQuantity(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId,
            @Parameter(description = "ID sản phẩm trong giỏ (seed: Bàn phím cơ 87 phím)",
                    example = "a0000000-0000-4000-8000-000000000001")
            @PathVariable UUID productId,
            @Valid @RequestBody CartQuantityRequest request
    ) {
        return cartService.updateQuantity(userId, productId, request);
    }

    /**
     * Xoá một sản phẩm cụ thể khỏi giỏ hàng.
     *
     * @param userId    ID user từ header {@code X-User-Id}
     * @param productId ID sản phẩm cần xoá
     * @return giỏ hàng sau khi xoá
     */
    @Operation(summary = "Xoá 1 sản phẩm khỏi giỏ")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng sau khi xoá")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không có trong giỏ")
    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId,
            @Parameter(description = "ID sản phẩm trong giỏ (seed: Sách Building Microservices)",
                    example = "a0000000-0000-4000-8000-000000000006")
            @PathVariable UUID productId
    ) {
        return cartService.removeItem(userId, productId);
    }

    /**
     * Xoá toàn bộ sản phẩm trong giỏ hàng của user hiện tại.
     *
     * @param userId ID user từ header {@code X-User-Id}
     * @return response rỗng với mã HTTP 204
     */
    @Operation(summary = "Xoá toàn bộ giỏ hàng")
    @ApiResponse(responseCode = "204", description = "Đã xoá")
    @DeleteMapping
    public ResponseEntity<Void> clearCart(
            @Parameter(description = "ID user (seed: Huy)",
                    example = "e0000000-0000-4000-8000-000000000001")
            @RequestHeader(UserHeaders.USER_ID) String userId
    ) {
        cartService.clear(userId);
        return ResponseEntity.noContent().build();
    }
}
