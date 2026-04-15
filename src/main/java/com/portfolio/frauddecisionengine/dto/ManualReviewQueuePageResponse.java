package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record ManualReviewQueuePageResponse(
        List<ManualReviewQueueItemResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
