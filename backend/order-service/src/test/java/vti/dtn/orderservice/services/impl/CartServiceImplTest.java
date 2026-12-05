package vti.dtn.orderservice.services.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.orderservice.client.ProductClient;
import vti.dtn.orderservice.client.ProductClient.ProductInfo;
import vti.dtn.orderservice.dtos.requests.CartItemRequest;
import vti.dtn.orderservice.dtos.requests.CartQuantityRequest;
import vti.dtn.orderservice.dtos.responses.CartResponse;
import vti.dtn.orderservice.entities.cart.CartItem;
import vti.dtn.orderservice.repositories.CartItemRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {
    private static final String USER = "user-1";
    private static final UUID KEYBOARD_ID = UUID.randomUUID();
    private static final UUID MOUSE_ID = UUID.randomUUID();
    private static final ProductInfo KEYBOARD =
            new ProductInfo(KEYBOARD_ID, "KB-01", "Keyboard", new BigDecimal("1000"), "Accessories", true);
    private static final ProductInfo MOUSE_INACTIVE =
            new ProductInfo(MOUSE_ID, "MS-01", "Mouse", new BigDecimal("500"), "Accessories", false);

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductClient productClient;

    @InjectMocks
    private CartServiceImpl cartService;

    @Test
    void viewJoinsProductInfoAndExcludesUnavailableFromTotal() {
        UUID deletedId = UUID.randomUUID();
        when(cartItemRepository.findByUserIdOrderByAddedAt(USER)).thenReturn(List.of(
                new CartItem(USER, KEYBOARD_ID, 2),
                new CartItem(USER, MOUSE_ID, 1),
                new CartItem(USER, deletedId, 3)));
        when(productClient.findByIds(anyList()))
                .thenReturn(List.of(KEYBOARD, MOUSE_INACTIVE));

        CartResponse cart = cartService.view(USER);

        assertEquals(3, cart.items().size());
        assertEquals(new BigDecimal("2000"), cart.total());
        assertEquals("Keyboard", cart.items().get(0).productName());
        assertFalse(cart.items().get(1).available());
        assertFalse(cart.items().get(2).available());
    }

    @Test
    void addItemIncreasesQuantityOfExistingItem() {
        CartItem existing = new CartItem(USER, KEYBOARD_ID, 2);
        when(productClient.findByIds(List.of(KEYBOARD_ID))).thenReturn(List.of(KEYBOARD));
        when(cartItemRepository.findByUserIdAndProductId(USER, KEYBOARD_ID)).thenReturn(Optional.of(existing));

        cartService.addItem(USER, new CartItemRequest(KEYBOARD_ID, 3));

        assertEquals(5, existing.getQuantity());
        verify(cartItemRepository).save(existing);
    }

    @Test
    void addItemRejectsQuantityAboveLimit() {
        when(productClient.findByIds(List.of(KEYBOARD_ID))).thenReturn(List.of(KEYBOARD));
        when(cartItemRepository.findByUserIdAndProductId(USER, KEYBOARD_ID))
                .thenReturn(Optional.of(new CartItem(USER, KEYBOARD_ID, 98)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(USER, new CartItemRequest(KEYBOARD_ID, 2)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void addItemFailsWhenProductIsUnavailable() {
        when(productClient.findByIds(List.of(MOUSE_ID))).thenReturn(List.of(MOUSE_INACTIVE));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(USER, new CartItemRequest(MOUSE_ID, 1)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void updateQuantityFailsWhenItemNotInCart() {
        when(cartItemRepository.findByUserIdAndProductId(USER, KEYBOARD_ID)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> cartService.updateQuantity(USER, KEYBOARD_ID, new CartQuantityRequest(1)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void removeItemDeletesCartItem() {
        CartItem existing = new CartItem(USER, KEYBOARD_ID, 1);
        when(cartItemRepository.findByUserIdAndProductId(USER, KEYBOARD_ID)).thenReturn(Optional.of(existing));

        cartService.removeItem(USER, KEYBOARD_ID);

        verify(cartItemRepository).delete(existing);
    }
}
