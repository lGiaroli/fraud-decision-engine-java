package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.NotBlank;

public record ManualReviewActionRequest(
        @NotBlank String actionType,
        String finalDecision,
        @NotBlank String analystName,
        String analystNotes
) {
}
