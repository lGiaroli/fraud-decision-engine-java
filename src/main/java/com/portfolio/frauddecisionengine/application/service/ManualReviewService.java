package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.audit.FraudAuditService;
import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.ManualReviewActionType;
import com.portfolio.frauddecisionengine.domain.ReviewStatus;
import com.portfolio.frauddecisionengine.dto.ManualReviewActionRequest;
import com.portfolio.frauddecisionengine.dto.ManualReviewActionResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewHistoryResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewQueueItemResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewQueuePageResponse;
import com.portfolio.frauddecisionengine.entity.FraudDecisionEntity;
import com.portfolio.frauddecisionengine.entity.ManualReviewActionEntity;
import com.portfolio.frauddecisionengine.exception.InvalidManualReviewActionException;
import com.portfolio.frauddecisionengine.exception.ResourceNotFoundException;
import com.portfolio.frauddecisionengine.repository.FraudDecisionRepository;
import com.portfolio.frauddecisionengine.repository.ManualReviewActionRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ManualReviewService {

    private final FraudDecisionRepository fraudDecisionRepository;
    private final ManualReviewActionRepository manualReviewActionRepository;
    private final FraudAuditService fraudAuditService;
    private final Clock clock;

    public ManualReviewService(
            FraudDecisionRepository fraudDecisionRepository,
            ManualReviewActionRepository manualReviewActionRepository,
            FraudAuditService fraudAuditService,
            Clock clock) {
        this.fraudDecisionRepository = fraudDecisionRepository;
        this.manualReviewActionRepository = manualReviewActionRepository;
        this.fraudAuditService = fraudAuditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ManualReviewQueuePageResponse getQueue(ReviewStatus reviewStatus, Pageable pageable) {
        ReviewStatus effectiveStatus = reviewStatus == null ? ReviewStatus.PENDING : reviewStatus;
        Page<FraudDecisionEntity> page = fraudDecisionRepository
                .findAllByReviewStatusOrderByEvaluatedAtDesc(effectiveStatus.name(), pageable);

        return new ManualReviewQueuePageResponse(
                page.getContent().stream().map(this::toQueueItemResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public ManualReviewHistoryResponse getHistory(String transactionId) {
        FraudDecisionEntity decision = getDecision(transactionId);
        List<ManualReviewActionResponse> actions = manualReviewActionRepository
                .findAllByTransactionIdOrderByCreatedAtDesc(decision.getTransactionId()).stream()
                .map(this::toActionResponse)
                .toList();

        return new ManualReviewHistoryResponse(decision.getTransactionId(), actions);
    }

    @Transactional
    public ManualReviewQueueItemResponse applyAction(String transactionId, ManualReviewActionRequest request) {
        FraudDecisionEntity decision = getDecision(transactionId);

        if (!ReviewStatus.PENDING.name().equals(decision.getReviewStatus())) {
            throw new InvalidManualReviewActionException(
                    "Transaction '%s' is not pending manual review".formatted(transactionId));
        }

        ManualReviewActionType actionType = parseActionType(request.actionType());
        Decision newFinalDecision = resolveFinalDecision(actionType, request.finalDecision());
        LocalDateTime now = LocalDateTime.now(clock);

        ManualReviewActionEntity actionEntity = new ManualReviewActionEntity(
                null,
                decision.getTransactionId(),
                actionType.name(),
                decision.getFinalDecision(),
                newFinalDecision.name(),
                request.analystName().trim(),
                trimToNull(request.analystNotes()),
                now
        );

        decision.setFinalDecision(newFinalDecision.name());
        decision.setReviewAction(actionType.name());
        decision.setReviewStatus(resolveReviewStatus(actionType).name());
        decision.setAnalystName(request.analystName().trim());
        decision.setAnalystNotes(trimToNull(request.analystNotes()));
        decision.setReviewedAt(now);

        fraudDecisionRepository.save(decision);
        manualReviewActionRepository.save(actionEntity);
        fraudAuditService.logManualReviewAction(actionEntity);

        return toQueueItemResponse(decision);
    }

    private FraudDecisionEntity getDecision(String transactionId) {
        return fraudDecisionRepository.findByTransactionId(transactionId.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fraud decision for transactionId '%s' was not found".formatted(transactionId)));
    }

    private ManualReviewActionType parseActionType(String actionType) {
        try {
            return ManualReviewActionType.valueOf(actionType.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidManualReviewActionException(
                    "Unsupported manual review action '%s'".formatted(actionType));
        }
    }

    private Decision resolveFinalDecision(ManualReviewActionType actionType, String requestedFinalDecision) {
        return switch (actionType) {
            case APPROVE -> Decision.APPROVE;
            case REJECT -> Decision.REJECT;
            case OVERRIDE -> {
                if (requestedFinalDecision == null || requestedFinalDecision.isBlank()) {
                    throw new InvalidManualReviewActionException(
                            "Override actions must include a finalDecision");
                }

                try {
                    Decision decision = Decision.valueOf(requestedFinalDecision.trim().toUpperCase());
                    if (decision == Decision.REVIEW) {
                        throw new InvalidManualReviewActionException(
                                "Override finalDecision must resolve to APPROVE or REJECT");
                    }
                    yield decision;
                } catch (IllegalArgumentException exception) {
                    throw new InvalidManualReviewActionException(
                            "Unsupported override finalDecision '%s'".formatted(requestedFinalDecision));
                }
            }
        };
    }

    private ReviewStatus resolveReviewStatus(ManualReviewActionType actionType) {
        return switch (actionType) {
            case APPROVE -> ReviewStatus.APPROVED;
            case REJECT -> ReviewStatus.REJECTED;
            case OVERRIDE -> ReviewStatus.OVERRIDDEN;
        };
    }

    private ManualReviewQueueItemResponse toQueueItemResponse(FraudDecisionEntity entity) {
        return new ManualReviewQueueItemResponse(
                entity.getTransactionId(),
                entity.getDecision(),
                entity.getFinalDecision(),
                entity.getReviewStatus(),
                entity.getRiskScore(),
                entity.getReasons(),
                entity.getEvaluatedAt(),
                entity.getReviewedAt(),
                entity.getEvaluationTimeMs(),
                entity.getAnalystName(),
                entity.getAnalystNotes()
        );
    }

    private ManualReviewActionResponse toActionResponse(ManualReviewActionEntity entity) {
        return new ManualReviewActionResponse(
                entity.getActionType(),
                entity.getPreviousFinalDecision(),
                entity.getNewFinalDecision(),
                entity.getAnalystName(),
                entity.getAnalystNotes(),
                entity.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
