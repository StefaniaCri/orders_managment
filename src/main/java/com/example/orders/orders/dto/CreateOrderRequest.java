package com.example.orders.orders.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(
        @NotBlank(message = "customerName must not be blank") String customerName,
        @NotNull(message = "amount is required")
        @Positive(message = "amount must be strictly positive") BigDecimal amount
) {}