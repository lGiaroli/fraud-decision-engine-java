package com.portfolio.frauddecisionengine.dto;

import java.time.LocalDateTime;

public record ConfigurationVersionSummaryResponse(
        int configurationVersion,
        boolean active,
        LocalDateTime createdAt
) {
}
