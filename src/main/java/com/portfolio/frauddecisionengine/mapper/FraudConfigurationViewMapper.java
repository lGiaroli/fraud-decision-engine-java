package com.portfolio.frauddecisionengine.mapper;

import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.dto.ActiveFraudConfigurationResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowConditionResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowNodeResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowResponse;
import com.portfolio.frauddecisionengine.dto.DecisionThresholdResponse;
import com.portfolio.frauddecisionengine.dto.RuleConfigurationResponse;
import com.portfolio.frauddecisionengine.flow.ActiveDecisionFlow;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeDefinition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class FraudConfigurationViewMapper {

    public ActiveFraudConfigurationResponse toResponse(
            ActiveFraudConfiguration configuration,
            ActiveDecisionFlow decisionFlow) {
        return new ActiveFraudConfigurationResponse(
                configuration.configurationVersion(),
                new DecisionThresholdResponse(
                        configuration.thresholds().reviewThreshold(),
                        configuration.thresholds().rejectThreshold()
                ),
                configuration.rules().values().stream()
                        .sorted(Comparator.comparing(rule -> rule.reasonCode().name()))
                        .map(this::toRuleResponse)
                        .toList(),
                new DecisionFlowResponse(
                        decisionFlow.flowId(),
                        decisionFlow.flowVersion(),
                        decisionFlow.startNodeId(),
                        toOrderedNodeResponses(decisionFlow)
                )
        );
    }

    private RuleConfigurationResponse toRuleResponse(RuleConfiguration configuration) {
        return new RuleConfigurationResponse(
                configuration.reasonCode().name(),
                configuration.enabled(),
                configuration.weight(),
                configuration.parameters()
        );
    }

    private List<DecisionFlowNodeResponse> toOrderedNodeResponses(ActiveDecisionFlow decisionFlow) {
        Set<String> orderedNodeIds = new LinkedHashSet<>();
        collectReachableNodes(decisionFlow, decisionFlow.startNodeId(), orderedNodeIds);

        decisionFlow.nodes().keySet().stream()
                .sorted()
                .forEach(orderedNodeIds::add);

        List<DecisionFlowNodeResponse> responses = new ArrayList<>();
        for (String nodeId : orderedNodeIds) {
            responses.add(toNodeResponse(decisionFlow.getNode(nodeId)));
        }
        return responses;
    }

    private void collectReachableNodes(ActiveDecisionFlow decisionFlow, String nodeId, Set<String> orderedNodeIds) {
        if (nodeId == null || !orderedNodeIds.add(nodeId)) {
            return;
        }

        DecisionFlowNodeDefinition node = decisionFlow.getNode(nodeId);
        if (node.onTrueNodeId() != null) {
            collectReachableNodes(decisionFlow, node.onTrueNodeId(), orderedNodeIds);
        }
        if (node.onFalseNodeId() != null) {
            collectReachableNodes(decisionFlow, node.onFalseNodeId(), orderedNodeIds);
        }
        if (node.nextNodeId() != null) {
            collectReachableNodes(decisionFlow, node.nextNodeId(), orderedNodeIds);
        }
    }

    private DecisionFlowNodeResponse toNodeResponse(DecisionFlowNodeDefinition node) {
        return new DecisionFlowNodeResponse(
                node.nodeId(),
                node.type().name(),
                toConditionResponse(node.condition()),
                node.onTrueNodeId(),
                node.onFalseNodeId(),
                node.rules().stream()
                        .map(ReasonCode::name)
                        .toList(),
                node.nextNodeId(),
                node.decisionStrategy() == null ? null : node.decisionStrategy().name()
        );
    }

    private DecisionFlowConditionResponse toConditionResponse(DecisionFlowConditionDefinition condition) {
        if (condition == null) {
            return null;
        }

        return new DecisionFlowConditionResponse(
                condition.type().name(),
                condition.attribute(),
                condition.expectedValue()
        );
    }
}
