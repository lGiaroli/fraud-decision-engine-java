package com.portfolio.frauddecisionengine.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.domain.FraudDecisionAudit;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.exception.ResourceNotFoundException;
import com.portfolio.frauddecisionengine.repository.FraudEventRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FraudEventService {

    private final FraudEventRepository fraudEventRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public FraudEventService(FraudEventRepository fraudEventRepository, ObjectMapper objectMapper, Clock clock) {
        this.fraudEventRepository = fraudEventRepository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public FraudEventEntity storeTransactionEvaluated(FraudAssessment assessment, FraudDecisionAudit audit) {
        String eventId = UUID.randomUUID().toString();
        FraudEventMetadata metadata = new FraudEventMetadata(
                eventId,
                TransactionEvaluatedV1.EVENT_TYPE,
                TransactionEvaluatedV1.EVENT_VERSION,
                TransactionEvaluatedV1.AGGREGATE_TYPE,
                assessment.transactionId(),
                assessment.evaluatedAt(),
                MDC.get("correlationId"),
                MDC.get("traceId")
        );

        TransactionEvaluatedV1 eventPayload = new TransactionEvaluatedV1(
                assessment.transactionId(),
                assessment.userId(),
                assessment.configurationVersion(),
                assessment.flowId(),
                assessment.flowVersion(),
                audit.reviewThreshold(),
                audit.rejectThreshold(),
                assessment.riskScore(),
                assessment.decision(),
                assessment.reasons().stream().map(Enum::name).toList(),
                audit.ruleEvaluations(),
                audit.decisionFlowTrace(),
                assessment.evaluatedAt(),
                assessment.evaluationTimeMs()
        );
        FraudEventEnvelope<TransactionEvaluatedV1> event = new FraudEventEnvelope<>(metadata, eventPayload);
        LocalDateTime createdAt = LocalDateTime.now(clock);

        return fraudEventRepository.save(new FraudEventEntity(
                null,
                eventId,
                TransactionEvaluatedV1.AGGREGATE_TYPE,
                assessment.transactionId(),
                TransactionEvaluatedV1.EVENT_TYPE,
                TransactionEvaluatedV1.EVENT_VERSION,
                EventPublicationStatus.PENDING,
                toPayload(event),
                0,
                null,
                assessment.evaluatedAt(),
                null,
                createdAt
        ));
    }

    @Transactional(readOnly = true)
    public List<FraudEventEntity> getPendingOutboxBatch(int batchSize) {
        int safeBatchSize = Math.min(Math.max(batchSize, 1), 100);
        return fraudEventRepository.findAllByPublicationStatusOrderByCreatedAtAsc(
                        EventPublicationStatus.PENDING,
                        PageRequest.of(0, safeBatchSize))
                .getContent();
    }

    public FraudEventEntity markPublished(String eventId) {
        FraudEventEntity event = getRequiredEvent(eventId);
        event.markPublished(LocalDateTime.now(clock));
        return fraudEventRepository.save(event);
    }

    public FraudEventEntity markFailed(String eventId, String errorMessage) {
        FraudEventEntity event = getRequiredEvent(eventId);
        event.markFailed(errorMessage);
        return fraudEventRepository.save(event);
    }

    private FraudEventEntity getRequiredEvent(String eventId) {
        return fraudEventRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fraud event '%s' was not found".formatted(eventId)));
    }

    private String toPayload(FraudEventEnvelope<TransactionEvaluatedV1> event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize fraud event payload", exception);
        }
    }
}
