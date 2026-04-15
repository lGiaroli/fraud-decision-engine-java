package com.portfolio.frauddecisionengine.dto;

import java.util.Map;

public record RuleConfigurationResponse(
        String reasonCode,
        boolean enabled,
        int weight,
        Map<String, String> parameters
) {
}
