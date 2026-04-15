package com.portfolio.frauddecisionengine.dto;

import java.time.LocalDateTime;

public record ManualReviewActionResponse(
        String actionType,
        String previousFinalDecision,
        String newFinalDecision,
        String analystName,
        String analystNotes,
        LocalDateTime createdAt
) {
}
