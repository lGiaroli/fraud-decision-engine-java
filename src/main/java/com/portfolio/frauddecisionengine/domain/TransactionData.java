package com.portfolio.frauddecisionengine.domain;

import java.math.BigDecimal;

public record TransactionData(
        String transactionId,
        String userId,
        BigDecimal amount,
        String currency,
        String merchantId,
        String channel,
        String country,
        String deviceId,
        String ipAddress
) {
}

