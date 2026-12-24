package vti.dtn.paymentservice.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import vti.dtn.paymentservice.events.OrderEvent;
import vti.dtn.paymentservice.events.Topics;
import vti.dtn.paymentservice.services.WalletService;

/**
 * Lang nghe su kien tu order-service. Chi xu ly PaymentRequested; cac su kien khac bo qua.
 */
@Component
public class OrderEventListener {

    private final WalletService walletService;
    private final PaymentEventPublisher publisher;
    private final JsonMapper json;

    public OrderEventListener(WalletService walletService,
                              PaymentEventPublisher publisher,
                              JsonMapper json) {
        this.walletService = walletService;
        this.publisher = publisher;
        this.json = json;
    }

    @KafkaListener(topics = Topics.ORDER_EVENTS)
    @Transactional
    public void onOrderEvent(String message) {
        OrderEvent event = json.readValue(message, OrderEvent.class);
        if (event instanceof OrderEvent.PaymentRequested requested) {
            walletService.pay(requested).ifPresent(publisher::publish);
        }
    }
}
