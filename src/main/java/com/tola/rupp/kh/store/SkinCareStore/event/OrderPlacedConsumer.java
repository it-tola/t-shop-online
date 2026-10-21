package com.tola.rupp.kh.store.SkinCareStore.event;

import com.tola.rupp.kh.store.SkinCareStore.config.KafkaTopicConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Example consumer. In a real project this lives in another service
 * (inventory, notification...) or in this app as a separate component.
 */
@Component
public class OrderPlacedConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderPlacedConsumer.class);

    @KafkaListener(topics = KafkaTopicConfig.ORDER_PLACED_TOPIC)
    public void handle(OrderPlacedEvent event) {
        log.info("Order {} received: user={}, total={}, items={}",
                event.orderNumber(), event.userId(), event.totalAmount(), event.items().size());
        // TODO: reduce stock, send email, etc.
    }
}