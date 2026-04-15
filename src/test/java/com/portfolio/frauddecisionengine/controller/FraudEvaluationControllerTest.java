package com.portfolio.frauddecisionengine.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.portfolio.frauddecisionengine.application.service.FraudDecisionQueryService;
import com.portfolio.frauddecisionengine.application.service.FraudEvaluationService;
import com.portfolio.frauddecisionengine.application.service.FraudEventQueryService;
import com.portfolio.frauddecisionengine.application.service.FraudConfigurationQueryService;
import com.portfolio.frauddecisionengine.config.ApplicationConfig;
import com.portfolio.frauddecisionengine.config.RequestTracingFilter;
import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.dto.ActiveFraudConfigurationResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowConditionResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowNodeResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowResponse;
import com.portfolio.frauddecisionengine.dto.DecisionThresholdResponse;
import com.portfolio.frauddecisionengine.dto.FraudDecisionResponse;
import com.portfolio.frauddecisionengine.dto.FraudEventPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudEventResponse;
import com.portfolio.frauddecisionengine.exception.TransactionPayloadConflictException;
import com.portfolio.frauddecisionengine.mapper.FraudDecisionMapper;
import com.portfolio.frauddecisionengine.mapper.FraudEventMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({
        FraudEvaluationController.class,
        FraudConfigurationController.class,
        HomeController.class,
        UiController.class
})
@Import({FraudDecisionMapper.class, FraudEventMapper.class, ApplicationConfig.class, RequestTracingFilter.class})
class FraudEvaluationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FraudEvaluationService fraudEvaluationService;

    @MockitoBean
    private FraudDecisionQueryService fraudDecisionQueryService;

    @MockitoBean
    private FraudEventQueryService fraudEventQueryService;

    @MockitoBean
    private FraudConfigurationQueryService fraudConfigurationQueryService;

    @Test
    void shouldEvaluateTransaction() throws Exception {
        FraudAssessment assessment = new FraudAssessment(
                "tx-1001",
                "user-55",
                2,
                "customer-segment-fraud-flow",
                1,
                72,
                Decision.REJECT,
                List.of(ReasonCode.HIGH_AMOUNT, ReasonCode.NEW_DEVICE, ReasonCode.FOREIGN_COUNTRY),
                LocalDateTime.of(2026, 4, 15, 10, 22),
                14
        );

        when(fraudEvaluationService.evaluate(any())).thenReturn(assessment);

        mockMvc.perform(post("/api/v1/fraud/evaluate")
                        .header(RequestTracingFilter.CORRELATION_ID_HEADER, "corr-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody())))
                .andExpect(status().isOk())
                .andExpect(header().string(RequestTracingFilter.CORRELATION_ID_HEADER, "corr-123"))
                .andExpect(header().exists(RequestTracingFilter.TRACE_ID_HEADER))
                .andExpect(jsonPath("$.transactionId").value("tx-1001"))
                .andExpect(jsonPath("$.configurationVersion").value(2))
                .andExpect(jsonPath("$.flowId").value("customer-segment-fraud-flow"))
                .andExpect(jsonPath("$.flowVersion").value(1))
                .andExpect(jsonPath("$.decision").value("REJECT"))
                .andExpect(jsonPath("$.riskScore").value(72))
                .andExpect(jsonPath("$.reasons[0]").value("HIGH_AMOUNT"));
    }

    @Test
    void shouldReturnValidationErrorsWhenRequestIsInvalid() throws Exception {
        String invalidRequest = """
                {
                  "transactionId": "",
                  "userId": "user-55",
                  "amount": 0,
                  "currency": "ARS",
                  "merchantId": "MERC-01",
                  "channel": "WEB",
                  "country": "AR",
                  "deviceId": "dev-888",
                  "ipAddress": "192.168.0.10"
                }
                """;

        mockMvc.perform(post("/api/v1/fraud/evaluate")
                        .header(RequestTracingFilter.CORRELATION_ID_HEADER, "corr-invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.correlationId").value("corr-invalid"))
                .andExpect(jsonPath("$.traceId").exists())
                .andExpect(jsonPath("$.validationErrors.transactionId").value("transactionId is required"))
                .andExpect(jsonPath("$.validationErrors.amount").value("amount must be greater than 0"));
    }

    @Test
    void shouldReturnDecisionByTransactionId() throws Exception {
        when(fraudDecisionQueryService.getByTransactionId("tx-1001"))
                .thenReturn(new FraudDecisionResponse(
                        "tx-1001",
                        1,
                        "customer-segment-fraud-flow",
                        1,
                        "REVIEW",
                        "REVIEW",
                        "PENDING",
                        50,
                        List.of("HIGH_AMOUNT", "NEW_DEVICE"),
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        null,
                        null,
                        12
                ));

        mockMvc.perform(get("/api/v1/fraud/decisions/tx-1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configurationVersion").value(1))
                .andExpect(jsonPath("$.flowId").value("customer-segment-fraud-flow"))
                .andExpect(jsonPath("$.decision").value("REVIEW"))
                .andExpect(jsonPath("$.riskScore").value(50));
    }

    @Test
    void shouldReturnEventByEventId() throws Exception {
        when(fraudEventQueryService.getByEventId("evt-1001"))
                .thenReturn(new FraudEventResponse(
                        "evt-1001",
                        "TRANSACTION",
                        "tx-1001",
                        "TransactionEvaluatedV1",
                        1,
                        "PENDING",
                        0,
                        null,
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        null,
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        JsonNodeFactory.instance.objectNode()
                                .putObject("metadata")
                                .put("eventType", "TransactionEvaluatedV1")
                ));

        mockMvc.perform(get("/api/v1/fraud/events/evt-1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value("evt-1001"))
                .andExpect(jsonPath("$.eventType").value("TransactionEvaluatedV1"))
                .andExpect(jsonPath("$.publicationStatus").value("PENDING"));
    }

    @Test
    void shouldReturnLatestTransactionEvent() throws Exception {
        when(fraudEventQueryService.getLatestTransactionEvent("tx-1001"))
                .thenReturn(new FraudEventResponse(
                        "evt-1001",
                        "TRANSACTION",
                        "tx-1001",
                        "TransactionEvaluatedV1",
                        1,
                        "PENDING",
                        0,
                        null,
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        null,
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        JsonNodeFactory.instance.objectNode()
                ));

        mockMvc.perform(get("/api/v1/fraud/transactions/tx-1001/latest-event"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value("evt-1001"))
                .andExpect(jsonPath("$.aggregateId").value("tx-1001"));
    }

    @Test
    void shouldListOutboxEventsFilteredByStatus() throws Exception {
        when(fraudEventQueryService.getAll(any(), any()))
                .thenReturn(new FraudEventPageResponse(
                        List.of(new FraudEventResponse(
                                "evt-1001",
                                "TRANSACTION",
                                "tx-1001",
                                "TransactionEvaluatedV1",
                                1,
                                "PENDING",
                                0,
                                null,
                                LocalDateTime.of(2026, 4, 15, 10, 22),
                                null,
                                LocalDateTime.of(2026, 4, 15, 10, 22),
                                JsonNodeFactory.instance.objectNode()
                        )),
                        0,
                        20,
                        1,
                        1,
                        true
                ));

        mockMvc.perform(get("/api/v1/fraud/events")
                        .param("status", "PENDING")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].eventId").value("evt-1001"))
                .andExpect(jsonPath("$.items[0].publicationStatus").value("PENDING"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldReturnConflictWhenTransactionIdIsReusedWithDifferentPayload() throws Exception {
        when(fraudEvaluationService.evaluate(any()))
                .thenThrow(new TransactionPayloadConflictException("tx-1001"));

        mockMvc.perform(post("/api/v1/fraud/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Transaction 'tx-1001' was already received with a different payload"));
    }

    @Test
    void shouldExposeApiInfoEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fraud Decision Engine"))
                .andExpect(jsonPath("$.endpoints.evaluateTransaction").value("POST /api/v1/fraud/evaluate"))
                .andExpect(jsonPath("$.endpoints.listOutboxEvents").value("GET /api/v1/fraud/events?status=PENDING&page=0&size=20"));
    }

    @Test
    void shouldExposeActiveConfiguration() throws Exception {
        when(fraudConfigurationQueryService.getActiveConfiguration())
                .thenReturn(new ActiveFraudConfigurationResponse(
                        1,
                        new DecisionThresholdResponse(40, 70),
                        List.of(new com.portfolio.frauddecisionengine.dto.RuleConfigurationResponse(
                                "HIGH_AMOUNT",
                                true,
                                30,
                                java.util.Map.of("amountThreshold", "100000")
                        )),
                        new DecisionFlowResponse(
                                "customer-segment-fraud-flow",
                                1,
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
                ));

        mockMvc.perform(get("/api/v1/fraud/configuration/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configurationVersion").value(1))
                .andExpect(jsonPath("$.thresholds.reviewThreshold").value(40))
                .andExpect(jsonPath("$.rules[0].reasonCode").value("HIGH_AMOUNT"))
                .andExpect(jsonPath("$.flow.flowId").value("customer-segment-fraud-flow"));
    }

    @Test
    void shouldForwardRootToDashboard() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl("/index.html"));
    }

    @Test
    void shouldReturnNotFoundForUnknownRoute() throws Exception {
        mockMvc.perform(get("/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    private Object requestBody() {
        return new Object() {
            public final String transactionId = "tx-1001";
            public final String userId = "user-55";
            public final BigDecimal amount = new BigDecimal("250000");
            public final String currency = "ARS";
            public final String merchantId = "MERC-01";
            public final String channel = "WEB";
            public final String country = "AR";
            public final String deviceId = "dev-888";
            public final String ipAddress = "192.168.0.10";
        };
    }
}
