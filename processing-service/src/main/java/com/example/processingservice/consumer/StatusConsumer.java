package com.example.processingservice.consumer;

import com.example.processingservice.dto.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class StatusConsumer {

    private final RestTemplate restTemplate;

    @Value("${order-service.url}")
    private String orderServiceUrl;

    @KafkaListener(topics = "orders.created", groupId = "order-processors-status")
    public void consume(OrderEvent event) {
        log.info("[STATUS] Processing order {}", event.getId());
        try {
            String url = orderServiceUrl + "/orders/" + event.getId() + "/status";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_PLAIN);
            HttpEntity<String> request = new HttpEntity<>("PROCESSING", headers);
            restTemplate.patchForObject(url, request, Object.class);
            log.info("[STATUS] Order {} status updated to PROCESSING", event.getId());
        } catch (Exception e) {
            log.error("[STATUS] Failed to update status for order {}: {}", event.getId(), e.getMessage());
        }
    }
}
