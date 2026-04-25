package com.example.processingservice.consumer;

import com.example.processingservice.dto.OrderEvent;
import com.example.processingservice.entity.Notification;
import com.example.processingservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationRepository notificationRepository;

    @KafkaListener(topics = "orders.created", groupId = "order-processors-notification")
    public void consume(OrderEvent event) {
        String message = String.format("Order %s for %s: %s x%d",
                event.getId(), event.getCustomerName(), event.getProduct(), event.getQuantity());

        log.info("[NOTIFICATION] {}", message);

        Notification notification = Notification.builder()
                .orderId(event.getId())
                .message(message)
                .sentAt(LocalDateTime.now())
                .build();

        notificationRepository.save(notification);
    }
}
