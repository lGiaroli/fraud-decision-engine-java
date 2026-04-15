package com.portfolio.frauddecisionengine.mapper;

import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.ReviewStatus;
import com.portfolio.frauddecisionengine.dto.FraudDecisionPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudDecisionResponse;
import com.portfolio.frauddecisionengine.entity.FraudDecisionEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class FraudDecisionMapper {

    public FraudDecisionEntity toEntity(FraudAssessment assessment) {
        return new FraudDecisionEntity(
                null,
                assessment.transactionId(),
                assessment.riskScore(),
                assessment.configurationVersion(),
                assessment.flowId(),
                assessment.flowVersion(),
                assessment.decision().name(),
                assessment.decision().name(),
                assessment.decision().name().equals("REVIEW") ? ReviewStatus.PENDING.name() : ReviewStatus.NOT_REQUIRED.name(),
                null,
                null,
                null,
                toReasonNames(assessment),
                assessment.evaluatedAt(),
                null,
                assessment.evaluationTimeMs()
        );
    }

    public FraudDecisionResponse toResponse(FraudAssessment assessment) {
        return new FraudDecisionResponse(
                assessment.transactionId(),
                assessment.configurationVersion(),
                assessment.flowId(),
                assessment.flowVersion(),
                assessment.decision().name(),
                assessment.decision().name(),
                assessment.decision().name().equals("REVIEW") ? ReviewStatus.PENDING.name() : ReviewStatus.NOT_REQUIRED.name(),
                assessment.riskScore(),
                toReasonNames(assessment),
                assessment.evaluatedAt(),
                null,
                null,
                assessment.evaluationTimeMs()
        );
    }

    public FraudDecisionResponse toResponse(FraudDecisionEntity entity) {
        return new FraudDecisionResponse(
                entity.getTransactionId(),
                entity.getConfigurationVersion(),
                entity.getFlowId(),
                entity.getFlowVersion(),
                entity.getDecision(),
                entity.getFinalDecision(),
                entity.getReviewStatus(),
                entity.getRiskScore(),
                entity.getReasons(),
                entity.getEvaluatedAt(),
                entity.getReviewedAt(),
                entity.getAnalystNotes(),
                entity.getEvaluationTimeMs()
        );
    }

    public FraudDecisionPageResponse toPageResponse(Page<FraudDecisionEntity> page) {
        List<FraudDecisionResponse> items = page.getContent().stream()
                .map(this::toResponse)
                .toList();

        return new FraudDecisionPageResponse(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    private List<String> toReasonNames(FraudAssessment assessment) {
        return assessment.reasons().stream()
                .map(Enum::name)
                .toList();
    }
}
