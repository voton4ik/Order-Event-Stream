package com.example.orderservice.producer;

import com.example.orderservice.entity.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderProducer {

    private final KafkaTemplate<String, Order> kafkaTemplate;

    @Value("${kafka.topic.orders-created}")
    private String topic;

    public void publish(Order order) {
        kafkaTemplate.send(topic, order.getId().toString(), order)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish order {}: {}", order.getId(), ex.getMessage());
                    } else {
                        log.info("Published order {} to topic {} partition {}",
                                order.getId(), topic, result.getRecordMetadata().partition());
                    }
                });
    }
}
