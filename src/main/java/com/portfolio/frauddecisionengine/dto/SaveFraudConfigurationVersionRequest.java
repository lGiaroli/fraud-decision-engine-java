package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record SaveFraudConfigurationVersionRequest(
        @Valid DecisionThresholdUpdateRequest thresholds,
        @NotEmpty List<@Valid EditableRuleConfigurationRequest> rules,
        @NotBlank String actorName,
        String notes,
        boolean activate
) {
}
