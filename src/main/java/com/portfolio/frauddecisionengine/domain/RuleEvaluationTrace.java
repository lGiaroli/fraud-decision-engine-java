package com.portfolio.frauddecisionengine.domain;

import java.util.Map;

public record RuleEvaluationTrace(
        ReasonCode reasonCode,
        int configurationVersion,
        boolean enabled,
        boolean matched,
        int weight,
        int contributedScore,
        long executionTimeMicros,
        Map<String, String> parameters
) {

    public RuleEvaluationTrace {
        parameters = Map.copyOf(parameters);
    }
}
