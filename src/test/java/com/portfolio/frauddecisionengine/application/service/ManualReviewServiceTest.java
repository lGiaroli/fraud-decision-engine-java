package com.portfolio.frauddecisionengine.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.frauddecisionengine.audit.FraudAuditService;
import com.portfolio.frauddecisionengine.dto.ManualReviewActionRequest;
import com.portfolio.frauddecisionengine.entity.FraudDecisionEntity;
import com.portfolio.frauddecisionengine.entity.ManualReviewActionEntity;
import com.portfolio.frauddecisionengine.exception.InvalidManualReviewActionException;
import com.portfolio.frauddecisionengine.repository.FraudDecisionRepository;
import com.portfolio.frauddecisionengine.repository.ManualReviewActionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ManualReviewServiceTest {

    @Mock
    private FraudDecisionRepository fraudDecisionRepository;

    @Mock
    private ManualReviewActionRepository manualReviewActionRepository;

    @Mock
    private FraudAuditService fraudAuditService;

    private ManualReviewService manualReviewService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-04-15T19:00:00Z"), ZoneOffset.UTC);
        manualReviewService = new ManualReviewService(
                fraudDecisionRepository,
                manualReviewActionRepository,
                fraudAuditService,
                clock
        );

        lenient().when(fraudDecisionRepository.save(any(FraudDecisionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(manualReviewActionRepository.save(any(ManualReviewActionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldApprovePendingReview() {
        FraudDecisionEntity pendingDecision = reviewDecision("tx-review-1001", "REVIEW", "REVIEW", "PENDING");
        when(fraudDecisionRepository.findByTransactionId("tx-review-1001")).thenReturn(Optional.of(pendingDecision));

        var response = manualReviewService.applyAction(
                "tx-review-1001",
                new ManualReviewActionRequest("APPROVE", null, "Lautaro Giaroli", "Trusted merchant")
        );

        assertThat(response.transactionId()).isEqualTo("tx-review-1001");
        assertThat(response.finalDecision()).isEqualTo("APPROVE");
        assertThat(response.reviewStatus()).isEqualTo("APPROVED");
        assertThat(response.analystName()).isEqualTo("Lautaro Giaroli");
        verify(fraudAuditService).logManualReviewAction(any(ManualReviewActionEntity.class));
    }

    @Test
    void shouldRequireFinalDecisionWhenOverrideActionIsRequested() {
        FraudDecisionEntity pendingDecision = reviewDecision("tx-review-1002", "REVIEW", "REVIEW", "PENDING");
        when(fraudDecisionRepository.findByTransactionId("tx-review-1002")).thenReturn(Optional.of(pendingDecision));

        assertThatThrownBy(() -> manualReviewService.applyAction(
                "tx-review-1002",
                new ManualReviewActionRequest("OVERRIDE", null, "Lautaro Giaroli", "Need explicit override")
        ))
                .isInstanceOf(InvalidManualReviewActionException.class)
                .hasMessageContaining("finalDecision");
    }

    @Test
    void shouldRejectActionsForResolvedReviews() {
        FraudDecisionEntity resolvedDecision = reviewDecision("tx-review-1003", "REVIEW", "APPROVE", "APPROVED");
        when(fraudDecisionRepository.findByTransactionId("tx-review-1003")).thenReturn(Optional.of(resolvedDecision));

        assertThatThrownBy(() -> manualReviewService.applyAction(
                "tx-review-1003",
                new ManualReviewActionRequest("REJECT", null, "Lautaro Giaroli", "Second pass")
        ))
                .isInstanceOf(InvalidManualReviewActionException.class)
                .hasMessageContaining("not pending manual review");
    }

    private FraudDecisionEntity reviewDecision(
            String transactionId,
            String decision,
            String finalDecision,
            String reviewStatus) {
        return new FraudDecisionEntity(
                10L,
                transactionId,
                52,
                3,
                "customer-segment-fraud-flow",
                2,
                decision,
                finalDecision,
                reviewStatus,
                null,
                null,
                null,
                List.of("HIGH_AMOUNT", "NEW_DEVICE"),
                LocalDateTime.of(2026, 4, 15, 15, 30),
                null,
                18
        );
    }
}
