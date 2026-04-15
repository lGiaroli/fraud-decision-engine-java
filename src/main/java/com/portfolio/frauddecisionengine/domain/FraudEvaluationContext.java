package com.portfolio.frauddecisionengine.domain;

import java.time.LocalDateTime;

public record FraudEvaluationContext(
        TransactionData transaction,
        boolean knownDevice,
        boolean blacklistedIp,
        long recentTransactionCount,
        LocalDateTime evaluatedAt
) {
}

