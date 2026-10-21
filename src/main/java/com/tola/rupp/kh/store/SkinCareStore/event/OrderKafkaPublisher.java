/*
package com.tola.rupp.kh.store.SkinCareStore.event;

import com.tola.rupp.kh.store.SkinCareStore.config.KafkaTopicConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

*/
/**
 * Sends the event to Kafka ONLY AFTER the DB transaction has committed.
 * If the order save fails/rolls back, nothing is sent to Kafka.
 *//*

@Component
public class OrderKafkaPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderKafkaPublisher.class);

    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;

    public OrderKafkaPublisher(KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlacedEvent event) {
        // key = orderId -> events of the same order stay in order (same partition)
        kafkaTemplate.send(KafkaTopicConfig.ORDER_PLACED_TOPIC, String.valueOf(event.orderId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send order {} to Kafka", event.orderNumber(), ex);
                    } else {
                        log.info("Sent order {} to Kafka (partition={}, offset={})",
                                event.orderNumber(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}*/
