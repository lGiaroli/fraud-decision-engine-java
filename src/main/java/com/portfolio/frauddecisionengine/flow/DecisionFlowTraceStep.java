package com.portfolio.frauddecisionengine.flow;

import java.util.Map;

public record DecisionFlowTraceStep(
        String nodeId,
        DecisionFlowNodeType nodeType,
        String outcome,
        Map<String, String> details
) {

    public DecisionFlowTraceStep {
        details = details == null ? Map.of() : Map.copyOf(details);
    }
}
