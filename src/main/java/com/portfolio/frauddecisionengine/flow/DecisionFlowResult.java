package com.portfolio.frauddecisionengine.flow;

import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import java.util.List;

public record DecisionFlowResult(
        String flowId,
        int flowVersion,
        int riskScore,
        Decision decision,
        List<ReasonCode> reasons,
        List<RuleEvaluationTrace> ruleEvaluations,
        DecisionFlowTrace decisionFlowTrace
) {

    public DecisionFlowResult {
        reasons = List.copyOf(reasons);
        ruleEvaluations = List.copyOf(ruleEvaluations);
    }
}
