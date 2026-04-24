package com.example.processingservice.repository;

import com.example.processingservice.entity.OrderAnalytics;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderAnalyticsRepository extends JpaRepository<OrderAnalytics, UUID> {
}
