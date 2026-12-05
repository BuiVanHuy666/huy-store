package vti.dtn.orderservice.services;

import vti.dtn.orderservice.dtos.requests.CartItemRequest;
import vti.dtn.orderservice.dtos.requests.CartQuantityRequest;
import vti.dtn.orderservice.dtos.responses.CartResponse;

import java.util.UUID;

/**
 * Nghiệp vụ quản lý giỏ hàng của từng user.
 */
public interface CartService {
    int MAX_QUANTITY = 99;

    /**
     * Xem giỏ hàng của user kèm tên/giá mới nhất từ {@code product-service}.
     *
     * @param userId ID của user
     * @return thông tin giỏ hàng và tổng tiền
     */
    CartResponse view(String userId);

    /**
     * Thêm sản phẩm vào giỏ hàng; nếu sản phẩm đã có trong giỏ thì cộng dồn số lượng.
     *
     * @param userId  ID của user
     * @param request ID sản phẩm và số lượng cần thêm
     * @return giỏ hàng sau khi thêm
     */
    CartResponse addItem(String userId, CartItemRequest request);

    /**
     * Cập nhật lại số lượng của một sản phẩm đang có trong giỏ hàng.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm trong giỏ
     * @param request   số lượng mới
     * @return giỏ hàng sau khi cập nhật
     */
    CartResponse updateQuantity(String userId, UUID productId, CartQuantityRequest request);

    /**
     * Xoá một sản phẩm khỏi giỏ hàng.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm cần xoá
     * @return giỏ hàng sau khi xoá
     */
    CartResponse removeItem(String userId, UUID productId);

    /**
     * Xoá toàn bộ sản phẩm trong giỏ hàng của user.
     *
     * @param userId ID của user
     */
    void clear(String userId);
}
