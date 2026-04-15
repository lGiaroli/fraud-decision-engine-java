package com.portfolio.frauddecisionengine.flow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DecisionFlowNodeDefinition(
        String nodeId,
        DecisionFlowNodeType type,
        DecisionFlowConditionDefinition condition,
        String onTrueNodeId,
        String onFalseNodeId,
        List<ReasonCode> rules,
        String nextNodeId,
        FlowDecisionStrategy decisionStrategy
) {

    public DecisionFlowNodeDefinition {
        rules = rules == null ? List.of() : List.copyOf(rules);
    }
}
