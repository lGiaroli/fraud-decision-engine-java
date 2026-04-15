package com.portfolio.frauddecisionengine.controller;

import com.portfolio.frauddecisionengine.dto.ApiInfoResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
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

    @GetMapping("/")
    public ResponseEntity<ApiInfoResponse> home() {
        return ResponseEntity.ok(new ApiInfoResponse(
                appName,
                appVersion,
                appDescription,
                Map.of(
                        "evaluateTransaction", "POST /api/v1/fraud/evaluate",
                        "getDecisionByTransactionId", "GET /api/v1/fraud/decisions/{transactionId}",
                        "listDecisions", "GET /api/v1/fraud/decisions?page=0&size=20",
                        "getEventByEventId", "GET /api/v1/fraud/events/{eventId}",
                        "listOutboxEvents", "GET /api/v1/fraud/events?status=PENDING&page=0&size=20",
                        "health", "GET /actuator/health",
                        "h2Console", "GET /h2-console"
                )
        ));
    }
}
