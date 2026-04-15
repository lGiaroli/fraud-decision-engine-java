package com.portfolio.frauddecisionengine.dto;

public record DecisionFlowConditionResponse(
        String type,
        String attribute,
        String expectedValue
) {
}
