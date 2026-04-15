package com.portfolio.frauddecisionengine.flow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DecisionFlowDefinition(
        String flowId,
        int flowVersion,
        String startNodeId,
        List<DecisionFlowNodeDefinition> nodes
) {

    public DecisionFlowDefinition {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
    }
}
