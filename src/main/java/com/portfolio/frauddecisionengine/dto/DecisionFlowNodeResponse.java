package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record DecisionFlowNodeResponse(
        String nodeId,
        String nodeType,
        DecisionFlowConditionResponse condition,
        String onTrueNodeId,
        String onFalseNodeId,
        List<String> rules,
        String nextNodeId,
        String decisionStrategy
) {
}
