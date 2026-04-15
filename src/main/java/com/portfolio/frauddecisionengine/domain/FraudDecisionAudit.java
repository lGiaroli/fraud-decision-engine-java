package com.portfolio.frauddecisionengine.domain;

import java.time.LocalDateTime;
import java.util.List;

public record FraudDecisionAudit(
        String transactionId,
        String userId,
        int configurationVersion,
        int reviewThreshold,
        int rejectThreshold,
        int riskScore,
        Decision decision,
        List<RuleEvaluationTrace> ruleEvaluations,
        LocalDateTime evaluatedAt,
        long evaluationTimeMs
) {

    public FraudDecisionAudit {
        ruleEvaluations = List.copyOf(ruleEvaluations);
    }
}
