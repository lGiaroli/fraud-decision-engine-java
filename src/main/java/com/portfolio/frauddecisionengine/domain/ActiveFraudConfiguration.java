package com.portfolio.frauddecisionengine.domain;

import java.util.Map;
import java.util.Optional;

public record ActiveFraudConfiguration(
        int configurationVersion,
        DecisionThresholdConfiguration thresholds,
        Map<ReasonCode, RuleConfiguration> rules
) {

    public ActiveFraudConfiguration {
        rules = Map.copyOf(rules);
    }

    public Optional<RuleConfiguration> findRule(ReasonCode reasonCode) {
        return Optional.ofNullable(rules.get(reasonCode));
    }
}

