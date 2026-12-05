package vti.dtn.orderservice.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.orderservice.client.ProductClient;
import vti.dtn.orderservice.dtos.requests.CartItemRequest;
import vti.dtn.orderservice.dtos.requests.CartQuantityRequest;
import vti.dtn.orderservice.dtos.responses.CartItemResponse;
import vti.dtn.orderservice.dtos.responses.CartResponse;
import vti.dtn.orderservice.entities.cart.CartItem;
import vti.dtn.orderservice.repositories.CartItemRepository;
import vti.dtn.orderservice.services.CartService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {
    private final CartItemRepository cartItemRepository;
    private final ProductClient productClient;

    /**
     * Lấy danh sách sản phẩm trong giỏ của user, ghép tên/giá mới nhất từ {@code product-service}
     * và tính tổng tiền cho các sản phẩm còn bán.
     *
     * @param userId ID của user
     * @return giỏ hàng hiện tại
     */
    @Override
    public CartResponse view(String userId) {
        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderByAddedAt(userId);
        Map<UUID, ProductClient.ProductInfo> products = loadProducts(cartItems);

        List<CartItemResponse> lines = cartItems.stream()
                .map(item -> toResponse(item, products.get(item.getProductId())))
                .toList();
        BigDecimal total = lines.stream()
                .filter(CartItemResponse::available)
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(lines, total);
    }

    /**
     * Kiểm tra sản phẩm tồn tại và đang bán bên {@code product-service}, sau đó thêm hoặc cộng dồn số lượng vào giỏ.
     *
     * @param userId  ID của user
     * @param request ID sản phẩm và số lượng cần thêm
     * @return giỏ hàng sau khi thêm
     */
    @Override
    @Transactional
    public CartResponse addItem(String userId, CartItemRequest request) {
        ProductClient.ProductInfo product = productClient.findByIds(List.of(request.productId())).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found: " + request.productId()));
        if (!product.active()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Product is not available: " + request.productId());
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, request.productId())
                .orElseGet(() -> new CartItem(userId, request.productId(), 0));
        item.increase(request.quantity());
        ensureQuantityLimit(item.getQuantity());
        cartItemRepository.save(item);
        return view(userId);
    }

    /**
     * Thay đổi số lượng của một sản phẩm đã có trong giỏ hàng.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm trong giỏ
     * @param request   số lượng mới
     * @return giỏ hàng sau khi cập nhật
     */
    @Override
    @Transactional
    public CartResponse updateQuantity(String userId, UUID productId, CartQuantityRequest request) {
        ensureQuantityLimit(request.quantity());
        CartItem item = findCartItem(userId, productId);
        item.setQuantity(request.quantity());
        cartItemRepository.save(item);
        return view(userId);
    }

    /**
     * Xoá một sản phẩm khỏi giỏ hàng của user.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm cần xoá
     * @return giỏ hàng sau khi xoá
     */
    @Override
    @Transactional
    public CartResponse removeItem(String userId, UUID productId) {
        cartItemRepository.delete(findCartItem(userId, productId));
        return view(userId);
    }

    /**
     * Xoá toàn bộ các dòng giỏ hàng thuộc về user.
     *
     * @param userId ID của user
     */
    @Override
    @Transactional
    public void clear(String userId) {
        cartItemRepository.deleteByUserId(userId);
    }

    /**
     * Gọi {@code product-service} để tải thông tin sản phẩm theo danh sách dòng giỏ hàng và lập map theo ID.
     *
     * @param cartItems các dòng trong giỏ hàng
     * @return map từ {@code productId} sang {@link ProductClient.ProductInfo}
     */
    private Map<UUID, ProductClient.ProductInfo> loadProducts(List<CartItem> cartItems) {
        if (cartItems.isEmpty()) {
            return Map.of();
        }
        List<UUID> productIds = cartItems.stream().map(CartItem::getProductId).toList();
        return productClient.findByIds(productIds).stream()
                .collect(Collectors.toMap(ProductClient.ProductInfo::id, Function.identity(), (a, b) -> a));
    }

    /**
     * Tìm một dòng giỏ hàng theo user và productId, ném HTTP 404 nếu không có trong giỏ.
     *
     * @param userId    ID của user
     * @param productId ID sản phẩm
     * @return entity {@link CartItem} tương ứng
     */
    private CartItem findCartItem(String userId, UUID productId) {
        return cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product is not in cart"));
    }

    /**
     * Đảm bảo số lượng của mỗi sản phẩm trong giỏ không vượt quá {@link #MAX_QUANTITY}.
     *
     * @param quantity số lượng cần kiểm tra
     */
    private static void ensureQuantityLimit(int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Quantity per product must not exceed " + MAX_QUANTITY);
        }
    }

    /**
     * Chuyển đổi một dòng giỏ hàng sang DTO response; nếu {@code product == null} nghĩa là sản phẩm
     * đã bị xoá bên {@code product-service} và sẽ được đánh dấu {@code available = false}.
     *
     * @param item    dòng giỏ hàng trong DB
     * @param product thông tin sản phẩm lấy từ {@code product-service} (có thể {@code null})
     * @return DTO biểu diễn một dòng giỏ hàng
     */
    private static CartItemResponse toResponse(CartItem item, ProductClient.ProductInfo product) {
        if (product == null) {
            return new CartItemResponse(item.getProductId(), null, null, item.getQuantity(),
                    BigDecimal.ZERO, false, item.getAddedAt());
        }
        return new CartItemResponse(
                item.getProductId(),
                product.name(),
                product.price(),
                item.getQuantity(),
                product.price().multiply(BigDecimal.valueOf(item.getQuantity())),
                product.active(),
                item.getAddedAt()
        );
    }
}
