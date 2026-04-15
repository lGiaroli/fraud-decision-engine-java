package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.NotBlank;

public record SaveDecisionFlowVersionRequest(
        @NotBlank String definitionJson,
        @NotBlank String actorName,
        String notes,
        boolean activate
) {
}
