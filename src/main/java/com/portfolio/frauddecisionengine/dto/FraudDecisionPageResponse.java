package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record FraudDecisionPageResponse(
        List<FraudDecisionResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}

