package com.portfolio.frauddecisionengine.controller;

import com.portfolio.frauddecisionengine.application.service.ManualReviewService;
import com.portfolio.frauddecisionengine.domain.ReviewStatus;
import com.portfolio.frauddecisionengine.dto.ManualReviewActionRequest;
import com.portfolio.frauddecisionengine.dto.ManualReviewHistoryResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewQueueItemResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewQueuePageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/fraud/reviews")
public class ManualReviewController {

    private final ManualReviewService manualReviewService;

    public ManualReviewController(ManualReviewService manualReviewService) {
        this.manualReviewService = manualReviewService;
    }

    @GetMapping
    public ResponseEntity<ManualReviewQueuePageResponse> getQueue(
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(manualReviewService.getQueue(status, PageRequest.of(page, size)));
    }

    @GetMapping("/{transactionId}/history")
    public ResponseEntity<ManualReviewHistoryResponse> getHistory(@PathVariable String transactionId) {
        return ResponseEntity.ok(manualReviewService.getHistory(transactionId));
    }

    @PostMapping("/{transactionId}/actions")
    public ResponseEntity<ManualReviewQueueItemResponse> applyAction(
            @PathVariable String transactionId,
            @Valid @RequestBody ManualReviewActionRequest request) {
        return ResponseEntity.ok(manualReviewService.applyAction(transactionId, request));
    }
}
