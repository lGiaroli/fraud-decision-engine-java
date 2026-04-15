package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.NotBlank;

public record ActivateDecisionFlowVersionRequest(
        @NotBlank String actorName,
        String notes
) {
}
