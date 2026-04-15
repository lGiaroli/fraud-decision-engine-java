package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import com.portfolio.frauddecisionengine.flow.DecisionFlowResult;
import com.portfolio.frauddecisionengine.flow.DecisionFlowTraceStep;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class FraudMetricsService {

    private final MeterRegistry meterRegistry;

    public FraudMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public Timer.Sample startEvaluationTimer() {
        return Timer.start(meterRegistry);
    }

    public void recordRuleMetrics(List<RuleEvaluationTrace> ruleEvaluations) {
        for (RuleEvaluationTrace trace : ruleEvaluations) {
            Counter.builder("fraud.rule.evaluations.total")
                    .description("Total rule evaluations")
                    .tag("rule", trace.reasonCode().name())
                    .tag("enabled", Boolean.toString(trace.enabled()))
                    .tag("matched", Boolean.toString(trace.matched()))
                    .tag("configurationVersion", Integer.toString(trace.configurationVersion()))
                    .register(meterRegistry)
                    .increment();

            Timer.builder("fraud.rule.duration")
                    .description("Execution time for individual fraud rules")
                    .tag("rule", trace.reasonCode().name())
                    .tag("enabled", Boolean.toString(trace.enabled()))
                    .tag("matched", Boolean.toString(trace.matched()))
                    .tag("configurationVersion", Integer.toString(trace.configurationVersion()))
                    .publishPercentileHistogram()
                    .publishPercentiles(0.5, 0.95, 0.99)
                    .register(meterRegistry)
                    .record(Duration.ofNanos(trace.executionTimeMicros() * 1_000));

            if (trace.matched()) {
                Counter.builder("fraud.rule.triggered.total")
                        .description("Total triggered fraud rules")
                        .tag("rule", trace.reasonCode().name())
                        .tag("configurationVersion", Integer.toString(trace.configurationVersion()))
                        .register(meterRegistry)
                        .increment();
            }
        }
    }

    public void recordDecisionMetrics(Timer.Sample timerSample, FraudAssessment assessment) {
        timerSample.stop(Timer.builder("fraud.evaluation.duration")
                .description("Execution time for fraud evaluations")
                .tag("decision", assessment.decision().name())
                .tag("configurationVersion", Integer.toString(assessment.configurationVersion()))
                .tag("flowId", assessment.flowId())
                .tag("flowVersion", Integer.toString(assessment.flowVersion()))
                .publishPercentileHistogram()
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry));

        Counter.builder("fraud.evaluation.total")
                .description("Total evaluated transactions")
                .tag("decision", assessment.decision().name())
                .tag("configurationVersion", Integer.toString(assessment.configurationVersion()))
                .tag("flowId", assessment.flowId())
                .tag("flowVersion", Integer.toString(assessment.flowVersion()))
                .register(meterRegistry)
                .increment();
    }

    public void recordEvaluationPhaseDuration(String phase, int configurationVersion, Duration duration) {
        Timer.builder("fraud.evaluation.phase.duration")
                .description("Execution time for fraud evaluation phases")
                .tag("phase", phase)
                .tag("configurationVersion", Integer.toString(configurationVersion))
                .publishPercentileHistogram()
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry)
                .record(duration);
    }

    public void recordReplayMetrics(FraudAssessment assessment) {
        Counter.builder("fraud.evaluation.replay.total")
                .description("Total idempotent replays of previous fraud evaluations")
                .tag("decision", assessment.decision().name())
                .tag("configurationVersion", Integer.toString(assessment.configurationVersion()))
                .tag("flowId", assessment.flowId())
                .tag("flowVersion", Integer.toString(assessment.flowVersion()))
                .register(meterRegistry)
                .increment();
    }

    public void recordFlowMetrics(DecisionFlowResult decisionFlowResult) {
        Counter.builder("fraud.flow.execution.total")
                .description("Total executed decision flows")
                .tag("flowId", decisionFlowResult.flowId())
                .tag("flowVersion", Integer.toString(decisionFlowResult.flowVersion()))
                .tag("decision", decisionFlowResult.decision().name())
                .register(meterRegistry)
                .increment();

        for (DecisionFlowTraceStep step : decisionFlowResult.decisionFlowTrace().steps()) {
            Counter.builder("fraud.flow.node.executions.total")
                    .description("Total executed decision flow nodes")
                    .tag("flowId", decisionFlowResult.flowId())
                    .tag("flowVersion", Integer.toString(decisionFlowResult.flowVersion()))
                    .tag("nodeId", step.nodeId())
                    .tag("nodeType", step.nodeType().name())
                    .tag("outcome", step.outcome())
                    .register(meterRegistry)
                    .increment();
        }
    }
}
