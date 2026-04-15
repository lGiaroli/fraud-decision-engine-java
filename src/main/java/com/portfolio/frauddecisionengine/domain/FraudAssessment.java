package com.portfolio.frauddecisionengine.domain;

import java.time.LocalDateTime;
import java.util.List;

public record FraudAssessment(
        String transactionId,
        String userId,
        int configurationVersion,
        String flowId,
        int flowVersion,
        int riskScore,
        Decision decision,
        List<ReasonCode> reasons,
        LocalDateTime evaluatedAt,
        long evaluationTimeMs
) {

    public FraudAssessment {
        reasons = List.copyOf(reasons);
    }
}
