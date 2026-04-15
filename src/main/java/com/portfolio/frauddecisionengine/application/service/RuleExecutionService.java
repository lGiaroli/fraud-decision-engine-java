package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.audit.FraudAuditService;
import com.portfolio.frauddecisionengine.config.PerformanceProperties;
import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import com.portfolio.frauddecisionengine.exception.InvalidDecisionFlowConfigurationException;
import com.portfolio.frauddecisionengine.rules.FraudRule;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class RuleExecutionService {

    private final Map<ReasonCode, FraudRule> fraudRuleRegistry;
    private final FraudAuditService fraudAuditService;
    private final PerformanceProperties performanceProperties;

    public RuleExecutionService(
            List<FraudRule> fraudRules,
            FraudAuditService fraudAuditService,
            PerformanceProperties performanceProperties) {
        this.fraudRuleRegistry = fraudRules.stream()
                .collect(Collectors.toMap(FraudRule::reasonCode, Function.identity()));
        this.fraudAuditService = fraudAuditService;
        this.performanceProperties = performanceProperties;
    }

    public List<RuleEvaluationTrace> evaluateRules(
            List<ReasonCode> reasonCodes,
            FraudEvaluationContext context,
            ActiveFraudConfiguration activeConfiguration) {
        return reasonCodes.stream()
                .map(reasonCode -> evaluateRule(reasonCode, context, activeConfiguration))
                .toList();
    }

    public RuleEvaluationTrace evaluateRule(
            ReasonCode reasonCode,
            FraudEvaluationContext context,
            ActiveFraudConfiguration activeConfiguration) {
        FraudRule rule = fraudRuleRegistry.get(reasonCode);
        if (rule == null) {
            throw new InvalidDecisionFlowConfigurationException(
                    "Active decision flow references unsupported rule '%s'".formatted(reasonCode));
        }

        RuleConfiguration configuration = activeConfiguration.findRule(reasonCode)
                .orElseThrow(() -> new InvalidDecisionFlowConfigurationException(
                        "Active decision flow references rule '%s' without active configuration".formatted(reasonCode)));

        if (!configuration.enabled()) {
            return new RuleEvaluationTrace(
                    rule.reasonCode(),
                    configuration.configurationVersion(),
                    false,
                    false,
                    configuration.weight(),
                    0,
                    0,
                    configuration.parameters()
            );
        }

        long startedAt = System.nanoTime();
        RuleResult result = rule.evaluate(context, configuration);
        long executionTimeMicros = Duration.ofNanos(System.nanoTime() - startedAt).toNanos() / 1_000;
        RuleEvaluationTrace trace = new RuleEvaluationTrace(
                rule.reasonCode(),
                configuration.configurationVersion(),
                true,
                result.matched(),
                configuration.weight(),
                result.matched() ? result.score() : 0,
                executionTimeMicros,
                configuration.parameters()
        );

        if (Duration.ofNanos(executionTimeMicros * 1_000).toMillis() >= performanceProperties.getSlowRuleThresholdMs()) {
            fraudAuditService.logSlowRule(
                    context.transaction().transactionId(),
                    trace,
                    performanceProperties.getSlowRuleThresholdMs()
            );
        }

        return trace;
    }
}
