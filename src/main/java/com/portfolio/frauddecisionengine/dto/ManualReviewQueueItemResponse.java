package com.portfolio.frauddecisionengine.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ManualReviewQueueItemResponse(
        String transactionId,
        String decision,
        String finalDecision,
        String reviewStatus,
        int riskScore,
        List<String> reasons,
        LocalDateTime evaluatedAt,
        LocalDateTime reviewedAt,
        long evaluationTimeMs,
        String analystName,
        String analystNotes
) {
}
