package com.portfolio.frauddecisionengine.flow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DecisionFlowConditionDefinition(
        DecisionFlowConditionType type,
        String attribute,
        String expectedValue
) {
}
