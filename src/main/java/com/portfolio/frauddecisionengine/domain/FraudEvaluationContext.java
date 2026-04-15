package com.portfolio.frauddecisionengine.domain;

import java.time.LocalDateTime;

public record FraudEvaluationContext(
        TransactionData transaction,
        boolean knownDevice,
        boolean blacklistedIp,
        long recentTransactionCount,
        LocalDateTime evaluatedAt
) {

    public CustomerType customerType() {
        return transaction.customerType();
    }

    public boolean hasDocumentFlag(String flagName) {
        return transaction.hasDocumentFlag(flagName);
    }
}

