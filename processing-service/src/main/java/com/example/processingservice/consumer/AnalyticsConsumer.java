package com.example.processingservice.consumer;

import com.example.processingservice.dto.OrderEvent;
import com.example.processingservice.entity.OrderAnalytics;
import com.example.processingservice.repository.OrderAnalyticsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsConsumer {

    private final OrderAnalyticsRepository orderAnalyticsRepository;

    @KafkaListener(topics = "orders.created", groupId = "order-processors-analytics")
    public void consume(OrderEvent event) {
        log.info("[ANALYTICS] Recording analytics for order {}", event.getId());

        OrderAnalytics analytics = OrderAnalytics.builder()
                .orderId(event.getId())
                .product(event.getProduct())
                .quantity(event.getQuantity())
                .price(event.getPrice())
                .processedAt(LocalDateTime.now())
                .build();

        orderAnalyticsRepository.save(analytics);
    }
}
