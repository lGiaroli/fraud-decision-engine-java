package com.portfolio.frauddecisionengine.dto;

import java.util.List;
import java.util.Map;

public record ApiInfoResponse(
        String name,
        String version,
        String description,
        String tagline,
        String uiExperience,
        List<String> capabilities,
        Map<String, String> documentation,
        Map<String, String> endpoints
) {
}

