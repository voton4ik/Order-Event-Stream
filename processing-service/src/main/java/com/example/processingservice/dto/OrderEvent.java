package com.example.processingservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderEvent {
    private UUID id;
    private String customerName;
    private String product;
    private int quantity;
    private BigDecimal price;
    private String status;
    private LocalDateTime createdAt;
}
