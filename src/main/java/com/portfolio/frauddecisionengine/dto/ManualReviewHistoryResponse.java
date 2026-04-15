package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record ManualReviewHistoryResponse(
        String transactionId,
        List<ManualReviewActionResponse> actions
) {
}
