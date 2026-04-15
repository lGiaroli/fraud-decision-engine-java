package com.portfolio.frauddecisionengine.dto;

import java.time.LocalDateTime;
import java.util.List;

public record FraudDecisionResponse(
        String transactionId,
        int configurationVersion,
        String flowId,
        int flowVersion,
        String decision,
        int riskScore,
        List<String> reasons,
        LocalDateTime evaluatedAt,
        long evaluationTimeMs
) {
}
