package vti.dtn.paymentservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;
import vti.dtn.paymentservice.events.PaymentEvent;
import vti.dtn.paymentservice.events.Topics;

/**
 * Gui ket qua thanh toan len Kafka SAU KHI transaction DB commit thanh cong.
 */
@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final ApplicationEventPublisher springEvents;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public PaymentEventPublisher(ApplicationEventPublisher springEvents,
                                 KafkaTemplate<String, String> kafka,
                                 JsonMapper json) {
        this.springEvents = springEvents;
        this.kafka = kafka;
        this.json = json;
    }

    public void publish(PaymentEvent event) {
        springEvents.publishEvent(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void sendAfterCommit(PaymentEvent event) {
        kafka.send(Topics.PAYMENT_EVENTS, event.orderId().toString(), json.writeValueAsString(event))
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish {} for order {}", event.getClass().getSimpleName(), event.orderId(), ex);
                    } else {
                        log.info("Published {} for order {} -> {}-{}@{}", event.getClass().getSimpleName(), event.orderId(),
                                result.getRecordMetadata().topic(), result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
