package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record FraudEvaluationRequest(
        @NotBlank(message = "transactionId is required")
        String transactionId,
        @NotBlank(message = "userId is required")
        String userId,
        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than 0")
        BigDecimal amount,
        @NotBlank(message = "currency is required")
        String currency,
        @NotBlank(message = "merchantId is required")
        String merchantId,
        @NotBlank(message = "channel is required")
        String channel,
        @NotBlank(message = "country is required")
        String country,
        @NotBlank(message = "deviceId is required")
        String deviceId,
        @NotBlank(message = "ipAddress is required")
        String ipAddress
) {
}

