package com.portfolio.frauddecisionengine.dto;

import jakarta.validation.constraints.NotBlank;

public record ActivateConfigurationVersionRequest(
        @NotBlank String actorName,
        String notes
) {
}
