package com.portfolio.frauddecisionengine.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;

public record FraudEventResponse(
        String eventId,
        String aggregateType,
        String aggregateId,
        String eventType,
        int eventVersion,
        String publicationStatus,
        int publishAttempts,
        String lastError,
        LocalDateTime occurredAt,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        JsonNode payload
) {
}
