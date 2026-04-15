package com.portfolio.frauddecisionengine.event;

public record FraudEventEnvelope<T>(
        FraudEventMetadata metadata,
        T payload
) {
}
