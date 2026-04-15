package com.portfolio.frauddecisionengine.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.application.service.FraudAdministrationService;
import com.portfolio.frauddecisionengine.config.ApplicationConfig;
import com.portfolio.frauddecisionengine.dto.ActiveFraudConfigurationResponse;
import com.portfolio.frauddecisionengine.dto.AdminConfigurationOverviewResponse;
import com.portfolio.frauddecisionengine.dto.ConfigurationChangeAuditResponse;
import com.portfolio.frauddecisionengine.dto.ConfigurationVersionSummaryResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowConditionResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowNodeResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowVersionSummaryResponse;
import com.portfolio.frauddecisionengine.dto.DecisionThresholdResponse;
import com.portfolio.frauddecisionengine.dto.RuleConfigurationResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FraudAdministrationController.class)
@Import(ApplicationConfig.class)
class FraudAdministrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FraudAdministrationService fraudAdministrationService;

    @Test
    void shouldExposeAdministrationOverview() throws Exception {
        when(fraudAdministrationService.getOverview()).thenReturn(sampleOverview());

        mockMvc.perform(get("/api/v1/fraud/admin/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeConfiguration.configurationVersion").value(4))
                .andExpect(jsonPath("$.configurationVersions[0].configurationVersion").value(4))
                .andExpect(jsonPath("$.flowVersions[0].flowId").value("customer-segment-fraud-flow"))
                .andExpect(jsonPath("$.recentAudits[0].actionType").value("ACTIVATE_VERSION"));
    }

    @Test
    void shouldSaveConfigurationVersion() throws Exception {
        when(fraudAdministrationService.saveConfigurationVersion(any())).thenReturn(sampleOverview());

        String request = """
                {
                  "thresholds": {
                    "reviewThreshold": 45,
                    "rejectThreshold": 80
                  },
                  "rules": [
                    {
                      "reasonCode": "HIGH_AMOUNT",
                      "enabled": true,
                      "weight": 35,
                      "parameters": {
                        "amountThreshold": "100000"
                      }
                    }
                  ],
                  "actorName": "Lautaro Giaroli",
                  "notes": "Adjusted thresholds",
                  "activate": true
                }
                """;

        mockMvc.perform(post("/api/v1/fraud/admin/configurations")
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeConfiguration.configurationVersion").value(4))
                .andExpect(jsonPath("$.activeConfiguration.thresholds.reviewThreshold").value(40));
    }

    @Test
    void shouldActivateFlowVersion() throws Exception {
        when(fraudAdministrationService.activateDecisionFlowVersion(any(), anyInt(), any()))
                .thenReturn(sampleOverview());

        mockMvc.perform(post("/api/v1/fraud/admin/flows/customer-segment-fraud-flow/2/activate")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "actorName", "Lautaro Giaroli",
                                "notes", "Promote flow"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeConfiguration.flow.flowVersion").value(2));
    }

    private AdminConfigurationOverviewResponse sampleOverview() {
        return new AdminConfigurationOverviewResponse(
                new ActiveFraudConfigurationResponse(
                        4,
                        new DecisionThresholdResponse(40, 70),
                        List.of(new RuleConfigurationResponse(
                                "HIGH_AMOUNT",
                                true,
                                30,
                                Map.of("amountThreshold", "100000")
                        )),
                        new DecisionFlowResponse(
                                "customer-segment-fraud-flow",
                                2,
                                "customer-segment-router",
                                List.of(new DecisionFlowNodeResponse(
                                        "customer-segment-router",
                                        "BRANCH",
                                        new DecisionFlowConditionResponse(
                                                "CUSTOMER_TYPE_EQUALS",
                                                "customerType",
                                                "ATA"
                                        ),
                                        "ata-document-rules",
                                        "base-risk-rules",
                                        List.of(),
                                        null,
                                        null
                                ))
                        )
                ),
                """
                {
                  "flowId": "customer-segment-fraud-flow",
                  "flowVersion": 2
                }
                """,
                List.of(new ConfigurationVersionSummaryResponse(4, true, LocalDateTime.of(2026, 4, 15, 14, 0))),
                List.of(new DecisionFlowVersionSummaryResponse(
                        "customer-segment-fraud-flow",
                        2,
                        true,
                        LocalDateTime.of(2026, 4, 15, 14, 5)
                )),
                List.of(new ConfigurationChangeAuditResponse(
                        101L,
                        "DECISION_FLOW",
                        "ACTIVATE_VERSION",
                        "customer-segment-fraud-flow",
                        2,
                        "Lautaro Giaroli",
                        "Promoted active flow",
                        "{}",
                        "{}",
                        LocalDateTime.of(2026, 4, 15, 14, 6)
                ))
        );
    }
}
