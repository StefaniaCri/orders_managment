package com.example.orders.orders.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.orders.orders.Orders.Status;

public record OrderResponse(
        Long id,
        String customerName,
        BigDecimal amount,
        Status status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
