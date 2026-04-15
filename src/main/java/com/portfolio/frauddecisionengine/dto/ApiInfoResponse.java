package com.portfolio.frauddecisionengine.dto;

import java.util.Map;

public record ApiInfoResponse(
        String name,
        String version,
        String description,
        Map<String, String> endpoints
) {
}

