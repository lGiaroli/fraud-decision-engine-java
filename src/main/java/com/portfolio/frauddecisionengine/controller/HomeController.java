package com.portfolio.frauddecisionengine.controller;

import com.portfolio.frauddecisionengine.dto.ApiInfoResponse;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/info")
public class HomeController {

    private final String appName;
    private final String appVersion;
    private final String appDescription;

    public HomeController(
            @Value("${info.app.name}") String appName,
            @Value("${info.app.version}") String appVersion,
            @Value("${info.app.description}") String appDescription) {
        this.appName = appName;
        this.appVersion = appVersion;
        this.appDescription = appDescription;
    }

    @GetMapping
    public ResponseEntity<ApiInfoResponse> home() {
        return ResponseEntity.ok(new ApiInfoResponse(
                appName,
                appVersion,
                appDescription,
                "Local-first fintech-style fraud decisioning workbench",
                "Modern SaaS dashboard at GET / with evaluation, replay, configuration admin, manual review, event, and observability views",
                List.of(
                        "Real-time transaction evaluation",
                        "Versioned rules and decision flow",
                        "UI-driven configuration admin with activation audit",
                        "Manual review queue with analyst actions and notes",
                        "Idempotent replay and conflict detection",
                        "Transactional outbox with TransactionEvaluatedV1",
                        "Structured logs, metrics, correlation ids, and latency percentiles"
                ),
                Map.ofEntries(
                        Map.entry("readme", "README.md"),
                        Map.entry("architecture", "docs/architecture.md"),
                        Map.entry("postman", "postman/fraud-decision-engine.postman_collection.json")
                ),
                Map.ofEntries(
                        Map.entry("dashboard", "GET /"),
                        Map.entry("apiInfo", "GET /api/v1/info"),
                        Map.entry("evaluateTransaction", "POST /api/v1/fraud/evaluate"),
                        Map.entry("getDecisionByTransactionId", "GET /api/v1/fraud/decisions/{transactionId}"),
                        Map.entry("listDecisions", "GET /api/v1/fraud/decisions?page=0&size=20"),
                        Map.entry("getActiveConfiguration", "GET /api/v1/fraud/configuration/active"),
                        Map.entry("getAdminOverview", "GET /api/v1/fraud/admin/overview"),
                        Map.entry("saveConfigurationVersion", "POST /api/v1/fraud/admin/configurations"),
                        Map.entry("activateConfigurationVersion", "POST /api/v1/fraud/admin/configurations/{configurationVersion}/activate"),
                        Map.entry("saveDecisionFlowVersion", "POST /api/v1/fraud/admin/flows"),
                        Map.entry("activateDecisionFlowVersion", "POST /api/v1/fraud/admin/flows/{flowId}/{flowVersion}/activate"),
                        Map.entry("listManualReviews", "GET /api/v1/fraud/reviews?status=PENDING&page=0&size=20"),
                        Map.entry("getManualReviewHistory", "GET /api/v1/fraud/reviews/{transactionId}/history"),
                        Map.entry("submitManualReviewAction", "POST /api/v1/fraud/reviews/{transactionId}/actions"),
                        Map.entry("getEventByEventId", "GET /api/v1/fraud/events/{eventId}"),
                        Map.entry("getLatestTransactionEvent", "GET /api/v1/fraud/transactions/{transactionId}/latest-event"),
                        Map.entry("listOutboxEvents", "GET /api/v1/fraud/events?status=PENDING&page=0&size=20"),
                        Map.entry("health", "GET /actuator/health"),
                        Map.entry("metrics", "GET /actuator/metrics"),
                        Map.entry("h2Console", "GET /h2-console")
                )
        ));
    }
}
