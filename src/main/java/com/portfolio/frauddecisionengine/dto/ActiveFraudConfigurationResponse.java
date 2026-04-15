package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record ActiveFraudConfigurationResponse(
        int configurationVersion,
        DecisionThresholdResponse thresholds,
        List<RuleConfigurationResponse> rules,
        DecisionFlowResponse flow
) {
}
