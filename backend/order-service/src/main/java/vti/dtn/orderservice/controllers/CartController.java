package vti.dtn.orderservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @Operation(summary = "Xem giỏ hàng", description = "Tên/giá sản phẩm được lấy mới nhất từ product-service.")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng hiện tại")
    @GetMapping
    public CartResponse view(@AuthenticationPrincipal Jwt jwt) {
        return cartService.view(jwt.getSubject());
    }

    @Operation(summary = "Thêm sản phẩm vào giỏ", description = "Nếu sản phẩm đã có trong giỏ thì cộng dồn số lượng.")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng sau khi thêm")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc vượt quá 99 sản phẩm")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không tồn tại")
    @ApiResponse(responseCode = "409", description = "Sản phẩm đã ngừng bán")
    @PostMapping("/items")
    public CartResponse addItem(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CartItemRequest request) {
        return cartService.addItem(jwt.getSubject(), request);
    }

    @Operation(summary = "Cập nhật số lượng sản phẩm trong giỏ")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng sau khi cập nhật")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không có trong giỏ")
    @PutMapping("/items/{productId}")
    public CartResponse updateQuantity(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID productId,
            @Valid @RequestBody CartQuantityRequest request
    ) {
        return cartService.updateQuantity(jwt.getSubject(), productId, request);
    }

    @Operation(summary = "Xoá 1 sản phẩm khỏi giỏ")
    @ApiResponse(responseCode = "200", description = "Giỏ hàng sau khi xoá")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không có trong giỏ")
    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID productId) {
        return cartService.removeItem(jwt.getSubject(), productId);
    }

    @Operation(summary = "Xoá toàn bộ giỏ hàng")
    @ApiResponse(responseCode = "204", description = "Đã xoá")
    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal Jwt jwt) {
        cartService.clear(jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
