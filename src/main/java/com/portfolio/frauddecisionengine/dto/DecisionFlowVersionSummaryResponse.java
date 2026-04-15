package com.portfolio.frauddecisionengine.dto;

import java.time.LocalDateTime;

public record DecisionFlowVersionSummaryResponse(
        String flowId,
        int flowVersion,
        boolean active,
        LocalDateTime createdAt
) {
}
