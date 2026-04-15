package com.portfolio.frauddecisionengine.domain;

import java.math.BigDecimal;
import java.util.Map;

public record TransactionData(
        String transactionId,
        String userId,
        BigDecimal amount,
        String currency,
        String merchantId,
        String channel,
        String country,
        String deviceId,
        String ipAddress,
        CustomerType customerType,
        Map<String, Boolean> documentFlags
) {

    public TransactionData {
        customerType = customerType == null ? CustomerType.STANDARD : customerType;
        documentFlags = documentFlags == null ? Map.of() : Map.copyOf(documentFlags);
    }

    public boolean hasDocumentFlag(String flagName) {
        if (flagName == null || flagName.isBlank()) {
            return false;
        }
        return documentFlags.getOrDefault(flagName.trim().toUpperCase(), false);
    }
}

