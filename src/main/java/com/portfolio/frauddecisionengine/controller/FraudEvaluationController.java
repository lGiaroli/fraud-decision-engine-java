package com.portfolio.frauddecisionengine.controller;

import com.portfolio.frauddecisionengine.application.service.FraudDecisionQueryService;
import com.portfolio.frauddecisionengine.application.service.FraudEvaluationService;
import com.portfolio.frauddecisionengine.application.service.FraudEventQueryService;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.dto.FraudDecisionPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudDecisionResponse;
import com.portfolio.frauddecisionengine.dto.FraudEventPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudEventResponse;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import com.portfolio.frauddecisionengine.mapper.FraudDecisionMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
@RequestMapping("/api/v1/fraud")
public class FraudEvaluationController {

    private final FraudEvaluationService fraudEvaluationService;
    private final FraudDecisionQueryService fraudDecisionQueryService;
    private final FraudEventQueryService fraudEventQueryService;
    private final FraudDecisionMapper fraudDecisionMapper;

    public FraudEvaluationController(
            FraudEvaluationService fraudEvaluationService,
            FraudDecisionQueryService fraudDecisionQueryService,
            FraudEventQueryService fraudEventQueryService,
            FraudDecisionMapper fraudDecisionMapper) {
        this.fraudEvaluationService = fraudEvaluationService;
        this.fraudDecisionQueryService = fraudDecisionQueryService;
        this.fraudEventQueryService = fraudEventQueryService;
        this.fraudDecisionMapper = fraudDecisionMapper;
    }

    @PostMapping("/evaluate")
    public ResponseEntity<FraudDecisionResponse> evaluate(@Valid @RequestBody FraudEvaluationRequest request) {
        FraudAssessment assessment = fraudEvaluationService.evaluate(request);
        return ResponseEntity.ok(fraudDecisionMapper.toResponse(assessment));
    }

    @GetMapping("/decisions/{transactionId}")
    public ResponseEntity<FraudDecisionResponse> getDecision(@PathVariable String transactionId) {
        return ResponseEntity.ok(fraudDecisionQueryService.getByTransactionId(transactionId));
    }

    @GetMapping("/decisions")
    public ResponseEntity<FraudDecisionPageResponse> getDecisions(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(fraudDecisionQueryService.getAll(PageRequest.of(page, size)));
    }

    @GetMapping("/events/{eventId}")
    public ResponseEntity<FraudEventResponse> getEvent(@PathVariable String eventId) {
        return ResponseEntity.ok(fraudEventQueryService.getByEventId(eventId));
    }

    @GetMapping("/transactions/{transactionId}/latest-event")
    public ResponseEntity<FraudEventResponse> getLatestTransactionEvent(@PathVariable String transactionId) {
        return ResponseEntity.ok(fraudEventQueryService.getLatestTransactionEvent(transactionId));
    }

    @GetMapping("/events")
    public ResponseEntity<FraudEventPageResponse> getEvents(
            @RequestParam(required = false) EventPublicationStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(fraudEventQueryService.getAll(status, PageRequest.of(page, size)));
    }
}
