package com.portfolio.frauddecisionengine.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.FraudDecisionAudit;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.event.EventAggregateType;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import com.portfolio.frauddecisionengine.event.FraudEventService;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeType;
import com.portfolio.frauddecisionengine.flow.DecisionFlowTrace;
import com.portfolio.frauddecisionengine.flow.DecisionFlowTraceStep;
import com.portfolio.frauddecisionengine.repository.FraudEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FraudEventServiceTest {

    @Mock
    private FraudEventRepository fraudEventRepository;

    private FraudEventService fraudEventService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-04-15T10:22:00Z"), ZoneOffset.UTC);
        fraudEventService = new FraudEventService(fraudEventRepository, new ObjectMapper().findAndRegisterModules(), clock);
    }

    @Test
    void shouldStorePendingOutboxEventWithVersionedEnvelope() {
        when(fraudEventRepository.save(any(FraudEventEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FraudAssessment assessment = new FraudAssessment(
                "tx-1001",
                "user-55",
                3,
                "customer-segment-fraud-flow",
                1,
                72,
                Decision.REJECT,
                List.of(ReasonCode.HIGH_AMOUNT, ReasonCode.NEW_DEVICE),
                LocalDateTime.of(2026, 4, 15, 10, 22),
                14
        );
        FraudDecisionAudit audit = new FraudDecisionAudit(
                "tx-1001",
                "user-55",
                3,
                40,
                70,
                72,
                Decision.REJECT,
                List.of(new RuleEvaluationTrace(
                        ReasonCode.HIGH_AMOUNT,
                        3,
                        true,
                        true,
                        30,
                        30,
                        250,
                        Map.of("amountThreshold", "100000")
                )),
                new DecisionFlowTrace(
                        "customer-segment-fraud-flow",
                        1,
                        List.of(new DecisionFlowTraceStep(
                                "score-decision",
                                DecisionFlowNodeType.DECISION,
                                "REJECT",
                                Map.of("riskScore", "72")
                        ))
                ),
                LocalDateTime.of(2026, 4, 15, 10, 22),
                14
        );

        FraudEventEntity savedEvent = fraudEventService.storeTransactionEvaluated(assessment, audit);

        assertThat(savedEvent.getEventId()).isNotBlank();
        assertThat(savedEvent.getAggregateType()).isEqualTo(EventAggregateType.TRANSACTION);
        assertThat(savedEvent.getAggregateId()).isEqualTo("tx-1001");
        assertThat(savedEvent.getEventType()).isEqualTo("TransactionEvaluatedV1");
        assertThat(savedEvent.getEventVersion()).isEqualTo(1);
        assertThat(savedEvent.getPublicationStatus()).isEqualTo(EventPublicationStatus.PENDING);
        assertThat(savedEvent.getPublishAttempts()).isZero();
        assertThat(savedEvent.getOccurredAt()).isEqualTo(LocalDateTime.of(2026, 4, 15, 10, 22));
        assertThat(savedEvent.getPayload()).contains("\"metadata\"");
        assertThat(savedEvent.getPayload()).contains("\"eventType\":\"TransactionEvaluatedV1\"");
        assertThat(savedEvent.getPayload()).contains("\"aggregateId\":\"tx-1001\"");
        assertThat(savedEvent.getPayload()).contains("\"payload\"");
        assertThat(savedEvent.getPayload()).contains("\"evaluationTimeMs\":14");
        assertThat(savedEvent.getPayload()).contains("\"flowId\":\"customer-segment-fraud-flow\"");
        assertThat(savedEvent.getPayload()).contains("\"decisionFlowTrace\"");
    }

    @Test
    void shouldUpdateOutboxPublicationStatus() {
        FraudEventEntity event = new FraudEventEntity(
                11L,
                "evt-11",
                EventAggregateType.TRANSACTION,
                "tx-1001",
                "TransactionEvaluatedV1",
                1,
                EventPublicationStatus.PENDING,
                "{\"metadata\":{},\"payload\":{}}",
                0,
                null,
                LocalDateTime.of(2026, 4, 15, 10, 22),
                null,
                LocalDateTime.of(2026, 4, 15, 10, 22)
        );

        when(fraudEventRepository.findByEventId("evt-11")).thenReturn(Optional.of(event));
        when(fraudEventRepository.save(any(FraudEventEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FraudEventEntity published = fraudEventService.markPublished("evt-11");

        assertThat(published.getPublicationStatus()).isEqualTo(EventPublicationStatus.PUBLISHED);
        assertThat(published.getPublishAttempts()).isEqualTo(1);
        assertThat(published.getPublishedAt()).isNotNull();

        FraudEventEntity failed = fraudEventService.markFailed("evt-11", "temporary downstream failure");

        assertThat(failed.getPublicationStatus()).isEqualTo(EventPublicationStatus.FAILED);
        assertThat(failed.getPublishAttempts()).isEqualTo(2);
        assertThat(failed.getLastError()).isEqualTo("temporary downstream failure");
    }
}
