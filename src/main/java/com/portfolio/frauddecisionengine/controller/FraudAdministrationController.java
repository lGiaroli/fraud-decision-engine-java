package com.portfolio.frauddecisionengine.controller;

import com.portfolio.frauddecisionengine.application.service.FraudAdministrationService;
import com.portfolio.frauddecisionengine.dto.ActivateConfigurationVersionRequest;
import com.portfolio.frauddecisionengine.dto.ActivateDecisionFlowVersionRequest;
import com.portfolio.frauddecisionengine.dto.AdminConfigurationOverviewResponse;
import com.portfolio.frauddecisionengine.dto.SaveDecisionFlowVersionRequest;
import com.portfolio.frauddecisionengine.dto.SaveFraudConfigurationVersionRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fraud/admin")
public class FraudAdministrationController {

    private final FraudAdministrationService fraudAdministrationService;

    public FraudAdministrationController(FraudAdministrationService fraudAdministrationService) {
        this.fraudAdministrationService = fraudAdministrationService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AdminConfigurationOverviewResponse> getOverview() {
        return ResponseEntity.ok(fraudAdministrationService.getOverview());
    }

    @PostMapping("/configurations")
    public ResponseEntity<AdminConfigurationOverviewResponse> saveConfigurationVersion(
            @Valid @RequestBody SaveFraudConfigurationVersionRequest request) {
        return ResponseEntity.ok(fraudAdministrationService.saveConfigurationVersion(request));
    }

    @PostMapping("/configurations/{configurationVersion}/activate")
    public ResponseEntity<AdminConfigurationOverviewResponse> activateConfigurationVersion(
            @PathVariable int configurationVersion,
            @Valid @RequestBody ActivateConfigurationVersionRequest request) {
        return ResponseEntity.ok(fraudAdministrationService.activateConfigurationVersion(configurationVersion, request));
    }

    @PostMapping("/flows")
    public ResponseEntity<AdminConfigurationOverviewResponse> saveDecisionFlowVersion(
            @Valid @RequestBody SaveDecisionFlowVersionRequest request) {
        return ResponseEntity.ok(fraudAdministrationService.saveDecisionFlowVersion(request));
    }

    @PostMapping("/flows/{flowId}/{flowVersion}/activate")
    public ResponseEntity<AdminConfigurationOverviewResponse> activateDecisionFlowVersion(
            @PathVariable String flowId,
            @PathVariable int flowVersion,
            @Valid @RequestBody ActivateDecisionFlowVersionRequest request) {
        return ResponseEntity.ok(fraudAdministrationService.activateDecisionFlowVersion(flowId, flowVersion, request));
    }
}
