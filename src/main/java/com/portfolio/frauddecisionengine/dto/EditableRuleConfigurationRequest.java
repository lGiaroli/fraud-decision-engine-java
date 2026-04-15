package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record EditableRuleConfigurationRequest(
        @NotBlank String reasonCode,
        boolean enabled,
        @Min(0) int weight,
        Map<String, String> parameters
) {
}
