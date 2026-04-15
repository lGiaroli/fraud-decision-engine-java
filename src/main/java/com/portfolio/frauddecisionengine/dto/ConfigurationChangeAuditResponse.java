package com.portfolio.frauddecisionengine.dto;

import java.time.LocalDateTime;

public record ConfigurationChangeAuditResponse(
        long id,
        String targetType,
        String actionType,
        String targetIdentifier,
        int targetVersion,
        String actorName,
        String notes,
        String previousPayload,
        String newPayload,
        LocalDateTime createdAt
) {
}
