package com.portfolio.frauddecisionengine.dto;

public record DecisionThresholdResponse(
        int reviewThreshold,
        int rejectThreshold
) {
}
