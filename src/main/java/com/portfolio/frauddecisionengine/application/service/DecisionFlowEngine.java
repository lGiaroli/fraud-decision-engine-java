package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import com.portfolio.frauddecisionengine.exception.InvalidDecisionFlowConfigurationException;
import com.portfolio.frauddecisionengine.flow.ActiveDecisionFlow;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionType;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeType;
import com.portfolio.frauddecisionengine.flow.DecisionFlowResult;
import com.portfolio.frauddecisionengine.flow.DecisionFlowTrace;
import com.portfolio.frauddecisionengine.flow.DecisionFlowTraceStep;
import com.portfolio.frauddecisionengine.flow.FlowDecisionStrategy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import org.springframework.stereotype.Service;

@Service
public class DecisionFlowEngine {

    private static final int MAX_FLOW_STEPS = 50;

    private final RuleExecutionService ruleExecutionService;

    public DecisionFlowEngine(RuleExecutionService ruleExecutionService) {
        this.ruleExecutionService = ruleExecutionService;
    }

    public DecisionFlowResult execute(
            FraudEvaluationContext context,
            ActiveFraudConfiguration activeFraudConfiguration,
            ActiveDecisionFlow activeDecisionFlow) {
        List<ReasonCode> reasons = new ArrayList<>();
        List<RuleEvaluationTrace> ruleEvaluations = new ArrayList<>();
        List<DecisionFlowTraceStep> traceSteps = new ArrayList<>();
        int riskScore = 0;
        String nodeId = activeDecisionFlow.startNodeId();

        for (int stepIndex = 0; stepIndex < MAX_FLOW_STEPS; stepIndex++) {
            DecisionFlowNodeDefinition node = activeDecisionFlow.getNode(nodeId);

            if (node.type() == DecisionFlowNodeType.BRANCH) {
                boolean matched = evaluateCondition(node.condition(), context);
                traceSteps.add(new DecisionFlowTraceStep(
                        node.nodeId(),
                        node.type(),
                        matched ? "TRUE" : "FALSE",
                        branchDetails(node.condition(), matched, context)
                ));
                nodeId = matched ? node.onTrueNodeId() : node.onFalseNodeId();
                continue;
            }

            if (node.type() == DecisionFlowNodeType.RULE_SET) {
                List<RuleEvaluationTrace> traces = ruleExecutionService.evaluateRules(
                        node.rules(),
                        context,
                        activeFraudConfiguration
                );
                ruleEvaluations.addAll(traces);

                List<String> matchedRules = new ArrayList<>();
                for (RuleEvaluationTrace trace : traces) {
                    if (trace.matched()) {
                        riskScore += trace.contributedScore();
                        reasons.add(trace.reasonCode());
                        matchedRules.add(trace.reasonCode().name());
                    }
                }

                traceSteps.add(new DecisionFlowTraceStep(
                        node.nodeId(),
                        node.type(),
                        "EVALUATED",
                        Map.of(
                                "evaluatedRules", joinRuleNames(node.rules()),
                                "matchedRules", matchedRules.isEmpty() ? "NONE" : String.join(",", matchedRules),
                                "accumulatedRiskScore", Integer.toString(riskScore)
                        )
                ));
                nodeId = node.nextNodeId();
                continue;
            }

            if (node.type() == DecisionFlowNodeType.DECISION) {
                Decision decision = resolveDecision(node, riskScore, activeFraudConfiguration);
                traceSteps.add(new DecisionFlowTraceStep(
                        node.nodeId(),
                        node.type(),
                        decision.name(),
                        decisionDetails(node, riskScore, activeFraudConfiguration)
                ));

                DecisionFlowTrace trace = new DecisionFlowTrace(
                        activeDecisionFlow.flowId(),
                        activeDecisionFlow.flowVersion(),
                        traceSteps
                );
                return new DecisionFlowResult(
                        activeDecisionFlow.flowId(),
                        activeDecisionFlow.flowVersion(),
                        riskScore,
                        decision,
                        reasons,
                        ruleEvaluations,
                        trace
                );
            }

            throw new InvalidDecisionFlowConfigurationException(
                    "Decision flow '%s' version %s contains unsupported node type '%s'"
                            .formatted(activeDecisionFlow.flowId(), activeDecisionFlow.flowVersion(), node.type()));
        }

        throw new InvalidDecisionFlowConfigurationException(
                "Decision flow '%s' version %s exceeded the maximum number of steps"
                        .formatted(activeDecisionFlow.flowId(), activeDecisionFlow.flowVersion()));
    }

    private boolean evaluateCondition(DecisionFlowConditionDefinition condition, FraudEvaluationContext context) {
        if (condition == null || condition.type() == null) {
            throw new InvalidDecisionFlowConfigurationException("Branch node is missing a valid condition");
        }

        if (condition.type() == DecisionFlowConditionType.CUSTOMER_TYPE_EQUALS) {
            if (condition.expectedValue() == null || condition.expectedValue().isBlank()) {
                throw new InvalidDecisionFlowConfigurationException(
                        "CUSTOMER_TYPE_EQUALS condition requires an expectedValue");
            }
            return context.customerType().name().equalsIgnoreCase(condition.expectedValue());
        }

        if (condition.type() == DecisionFlowConditionType.DOCUMENT_PRESENT) {
            if (condition.attribute() == null || condition.attribute().isBlank()) {
                throw new InvalidDecisionFlowConfigurationException(
                        "DOCUMENT_PRESENT condition requires an attribute");
            }
            return context.hasDocumentFlag(condition.attribute());
        }

        throw new InvalidDecisionFlowConfigurationException(
                "Unsupported decision flow condition type '%s'".formatted(condition.type()));
    }

    private Decision resolveDecision(
            DecisionFlowNodeDefinition node,
            int riskScore,
            ActiveFraudConfiguration activeFraudConfiguration) {
        FlowDecisionStrategy strategy = node.decisionStrategy() == null
                ? FlowDecisionStrategy.SCORE_THRESHOLDS
                : node.decisionStrategy();

        return switch (strategy) {
            case SCORE_THRESHOLDS -> activeFraudConfiguration.thresholds().decide(riskScore);
            case FORCE_APPROVE -> Decision.APPROVE;
            case FORCE_REVIEW -> Decision.REVIEW;
            case FORCE_REJECT -> Decision.REJECT;
        };
    }

    private Map<String, String> branchDetails(
            DecisionFlowConditionDefinition condition,
            boolean matched,
            FraudEvaluationContext context) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("conditionType", condition.type().name());
        details.put("attribute", condition.attribute() == null ? "" : condition.attribute());
        details.put("expectedValue", condition.expectedValue() == null ? "" : condition.expectedValue());
        details.put("customerType", context.customerType().name());
        details.put("result", Boolean.toString(matched));
        return details;
    }

    private Map<String, String> decisionDetails(
            DecisionFlowNodeDefinition node,
            int riskScore,
            ActiveFraudConfiguration activeFraudConfiguration) {
        FlowDecisionStrategy strategy = node.decisionStrategy() == null
                ? FlowDecisionStrategy.SCORE_THRESHOLDS
                : node.decisionStrategy();

        Map<String, String> details = new LinkedHashMap<>();
        details.put("strategy", strategy.name());
        details.put("riskScore", Integer.toString(riskScore));
        details.put("reviewThreshold", Integer.toString(activeFraudConfiguration.thresholds().reviewThreshold()));
        details.put("rejectThreshold", Integer.toString(activeFraudConfiguration.thresholds().rejectThreshold()));
        return details;
    }

    private String joinRuleNames(List<ReasonCode> reasonCodes) {
        StringJoiner joiner = new StringJoiner(",");
        for (ReasonCode reasonCode : reasonCodes) {
            joiner.add(reasonCode.name());
        }
        return joiner.toString();
    }
}
