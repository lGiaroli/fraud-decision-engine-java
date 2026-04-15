package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.dto.ActiveFraudConfigurationResponse;
import com.portfolio.frauddecisionengine.mapper.FraudConfigurationViewMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FraudConfigurationQueryService {

    private final FraudConfigurationService fraudConfigurationService;
    private final DecisionFlowConfigurationService decisionFlowConfigurationService;
    private final FraudConfigurationViewMapper fraudConfigurationViewMapper;

    public FraudConfigurationQueryService(
            FraudConfigurationService fraudConfigurationService,
            DecisionFlowConfigurationService decisionFlowConfigurationService,
            FraudConfigurationViewMapper fraudConfigurationViewMapper) {
        this.fraudConfigurationService = fraudConfigurationService;
        this.decisionFlowConfigurationService = decisionFlowConfigurationService;
        this.fraudConfigurationViewMapper = fraudConfigurationViewMapper;
    }

    public ActiveFraudConfigurationResponse getActiveConfiguration() {
        return fraudConfigurationViewMapper.toResponse(
                fraudConfigurationService.getActiveConfiguration(),
                decisionFlowConfigurationService.getActiveFlow()
        );
    }
}
