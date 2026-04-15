package com.portfolio.frauddecisionengine.event;

import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import java.time.LocalDateTime;
import java.util.List;

public record TransactionEvaluatedV1(
        String transactionId,
        String userId,
        int configurationVersion,
        int reviewThreshold,
        int rejectThreshold,
        int riskScore,
        Decision decision,
        List<String> reasons,
        List<RuleEvaluationTrace> ruleEvaluations,
        LocalDateTime evaluatedAt,
        long evaluationTimeMs
) {
    public static final String EVENT_TYPE = "TransactionEvaluatedV1";
    public static final int EVENT_VERSION = 1;
    public static final EventAggregateType AGGREGATE_TYPE = EventAggregateType.TRANSACTION;
}
