package vti.dtn.paymentservice.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vti.dtn.paymentservice.entities.Wallet;
import vti.dtn.paymentservice.entities.WalletTransaction;
import vti.dtn.paymentservice.events.OrderEvent;
import vti.dtn.paymentservice.events.PaymentEvent;
import vti.dtn.paymentservice.repositories.WalletRepository;
import vti.dtn.paymentservice.repositories.WalletTransactionRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository wallets;

    @Mock
    private WalletTransactionRepository transactions;

    private WalletService service;

    @BeforeEach
    void setUp() {
        service = new WalletService(wallets, transactions, new BigDecimal("20000000"), null);
    }

    @Test
    void payDebitsWalletAndReturnsSucceeded() {
        UUID eventId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Wallet wallet = new Wallet("user-1", new BigDecimal("1000000"));
        when(transactions.findByEventId(eventId)).thenReturn(Optional.empty());
        when(transactions.existsByOrderIdAndTypeAndStatus(orderId, WalletTransaction.Type.PAYMENT, WalletTransaction.Status.SUCCESS))
                .thenReturn(false);
        when(wallets.findById("user-1")).thenReturn(Optional.of(wallet));
        when(wallets.findForUpdate("user-1")).thenReturn(Optional.of(wallet));

        Optional<PaymentEvent> result = service.pay(new OrderEvent.PaymentRequested(
                eventId, orderId, "user-1", new BigDecimal("250000"), Instant.now()));

        assertTrue(result.isPresent());
        PaymentEvent.PaymentSucceeded ok = assertInstanceOf(PaymentEvent.PaymentSucceeded.class, result.get());
        assertEquals(new BigDecimal("750000"), ok.balanceAfter());
        assertEquals(new BigDecimal("750000"), wallet.getBalance());
        verify(transactions).save(any(WalletTransaction.class));
    }

    @Test
    void payReturnsFailedWhenInsufficientBalance() {
        UUID eventId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Wallet wallet = new Wallet("user-1", new BigDecimal("100000"));
        when(transactions.findByEventId(eventId)).thenReturn(Optional.empty());
        when(transactions.existsByOrderIdAndTypeAndStatus(orderId, WalletTransaction.Type.PAYMENT, WalletTransaction.Status.SUCCESS))
                .thenReturn(false);
        when(wallets.findById("user-1")).thenReturn(Optional.of(wallet));
        when(wallets.findForUpdate("user-1")).thenReturn(Optional.of(wallet));

        Optional<PaymentEvent> result = service.pay(new OrderEvent.PaymentRequested(
                eventId, orderId, "user-1", new BigDecimal("250000"), Instant.now()));

        assertTrue(result.isPresent());
        assertInstanceOf(PaymentEvent.PaymentFailed.class, result.get());
        assertEquals(new BigDecimal("100000"), wallet.getBalance());
    }

    @Test
    void payIsIdempotentOnDuplicateEventId() {
        UUID eventId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        WalletTransaction existingTx = WalletTransaction.payment("user-1", new BigDecimal("250000"), orderId, eventId);
        Wallet wallet = new Wallet("user-1", new BigDecimal("750000"));
        when(transactions.findByEventId(eventId)).thenReturn(Optional.of(existingTx));
        when(wallets.findById("user-1")).thenReturn(Optional.of(wallet));

        Optional<PaymentEvent> result = service.pay(new OrderEvent.PaymentRequested(
                eventId, orderId, "user-1", new BigDecimal("250000"), Instant.now()));

        assertTrue(result.isPresent());
        assertInstanceOf(PaymentEvent.PaymentSucceeded.class, result.get());
        verify(wallets, never()).findForUpdate(any());
        verify(transactions, never()).save(any());
    }
}
