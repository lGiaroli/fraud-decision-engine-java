package com.portfolio.frauddecisionengine.flow;

import com.portfolio.frauddecisionengine.exception.InvalidDecisionFlowConfigurationException;
import java.util.Map;

public record ActiveDecisionFlow(
        String flowId,
        int flowVersion,
        String startNodeId,
        Map<String, DecisionFlowNodeDefinition> nodes
) {

    public ActiveDecisionFlow {
        nodes = Map.copyOf(nodes);
    }

    public DecisionFlowNodeDefinition getNode(String nodeId) {
        DecisionFlowNodeDefinition node = nodes.get(nodeId);
        if (node == null) {
            throw new InvalidDecisionFlowConfigurationException(
                    "Decision flow '%s' version %s references unknown node '%s'"
                            .formatted(flowId, flowVersion, nodeId));
        }
        return node;
    }
}
