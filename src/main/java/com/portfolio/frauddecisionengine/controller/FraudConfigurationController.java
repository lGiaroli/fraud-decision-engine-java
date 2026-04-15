package com.portfolio.frauddecisionengine.controller;

import com.portfolio.frauddecisionengine.application.service.FraudConfigurationQueryService;
import com.portfolio.frauddecisionengine.dto.ActiveFraudConfigurationResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fraud/configuration")
public class FraudConfigurationController {

    private final FraudConfigurationQueryService fraudConfigurationQueryService;

    public FraudConfigurationController(FraudConfigurationQueryService fraudConfigurationQueryService) {
        this.fraudConfigurationQueryService = fraudConfigurationQueryService;
    }

    @GetMapping("/active")
    public ResponseEntity<ActiveFraudConfigurationResponse> getActiveConfiguration() {
        return ResponseEntity.ok(fraudConfigurationQueryService.getActiveConfiguration());
    }
}
