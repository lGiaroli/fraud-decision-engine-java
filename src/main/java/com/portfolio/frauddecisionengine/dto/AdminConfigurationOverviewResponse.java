package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record AdminConfigurationOverviewResponse(
        ActiveFraudConfigurationResponse activeConfiguration,
        String activeFlowDefinitionJson,
        List<ConfigurationVersionSummaryResponse> configurationVersions,
        List<DecisionFlowVersionSummaryResponse> flowVersions,
        List<ConfigurationChangeAuditResponse> recentAudits
) {
}
