package com.portfolio.frauddecisionengine.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "fraud.performance")
public class PerformanceProperties {

    private long slowRuleThresholdMs = 5;
    private long slowEvaluationThresholdMs = 25;

    public long getSlowRuleThresholdMs() {
        return slowRuleThresholdMs;
    }

    public void setSlowRuleThresholdMs(long slowRuleThresholdMs) {
        this.slowRuleThresholdMs = slowRuleThresholdMs;
    }

    public long getSlowEvaluationThresholdMs() {
        return slowEvaluationThresholdMs;
    }

    public void setSlowEvaluationThresholdMs(long slowEvaluationThresholdMs) {
        this.slowEvaluationThresholdMs = slowEvaluationThresholdMs;
    }
}
