package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.Min;

public record DecisionThresholdUpdateRequest(
        @Min(0) int reviewThreshold,
        @Min(0) int rejectThreshold
) {
}
