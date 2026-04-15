package com.portfolio.frauddecisionengine.domain;

import java.math.BigDecimal;
import java.util.Map;

public record RuleConfiguration(
        ReasonCode reasonCode,
        int configurationVersion,
        boolean enabled,
        int weight,
        Map<String, String> parameters
) {

    public RuleConfiguration {
        parameters = Map.copyOf(parameters);
    }

    public String stringParameter(String key) {
        String value = parameters.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing parameter '%s' for rule %s".formatted(key, reasonCode));
        }
        return value.trim();
    }

    public String stringParameter(String key, String defaultValue) {
        String value = parameters.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }

    public int intParameter(String key) {
        return Integer.parseInt(stringParameter(key));
    }

    public int intParameter(String key, int defaultValue) {
        String value = parameters.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(value.trim());
    }

    public BigDecimal decimalParameter(String key) {
        return new BigDecimal(stringParameter(key));
    }
}

