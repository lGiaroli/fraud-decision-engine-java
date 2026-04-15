package com.portfolio.frauddecisionengine.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.dto.FraudEventPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudEventResponse;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class FraudEventMapper {

    private final ObjectMapper objectMapper;

    public FraudEventMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public FraudEventResponse toResponse(FraudEventEntity entity) {
        return new FraudEventResponse(
                entity.getEventId(),
                entity.getAggregateType().name(),
                entity.getAggregateId(),
                entity.getEventType(),
                entity.getEventVersion(),
                entity.getPublicationStatus().name(),
                entity.getPublishAttempts(),
                entity.getLastError(),
                entity.getOccurredAt(),
                entity.getPublishedAt(),
                entity.getCreatedAt(),
                toJsonNode(entity.getPayload())
        );
    }

    public FraudEventPageResponse toPageResponse(Page<FraudEventEntity> page) {
        List<FraudEventResponse> items = page.getContent().stream()
                .map(this::toResponse)
                .toList();

        return new FraudEventPageResponse(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    private JsonNode toJsonNode(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not deserialize fraud event payload", exception);
        }
    }
}
