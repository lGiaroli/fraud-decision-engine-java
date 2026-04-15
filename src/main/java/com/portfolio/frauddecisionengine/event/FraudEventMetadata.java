package com.portfolio.frauddecisionengine.event;

import java.time.LocalDateTime;

public record FraudEventMetadata(
        String eventId,
        String eventType,
        int eventVersion,
        EventAggregateType aggregateType,
        String aggregateId,
        LocalDateTime occurredAt,
        String correlationId,
        String traceId
) {
}
