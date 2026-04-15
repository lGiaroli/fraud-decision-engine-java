package com.portfolio.frauddecisionengine.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.application.service.ManualReviewService;
import com.portfolio.frauddecisionengine.config.ApplicationConfig;
import com.portfolio.frauddecisionengine.dto.ManualReviewActionResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewHistoryResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewQueueItemResponse;
import com.portfolio.frauddecisionengine.dto.ManualReviewQueuePageResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ManualReviewController.class)
@Import(ApplicationConfig.class)
class ManualReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ManualReviewService manualReviewService;

    @Test
    void shouldListPendingManualReviews() throws Exception {
        when(manualReviewService.getQueue(any(), any())).thenReturn(new ManualReviewQueuePageResponse(
                List.of(sampleQueueItem("tx-review-1001", "REVIEW", "REVIEW", "PENDING")),
                0,
                20,
                1,
                1,
                true
        ));

        mockMvc.perform(get("/api/v1/fraud/reviews")
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].transactionId").value("tx-review-1001"))
                .andExpect(jsonPath("$.items[0].reviewStatus").value("PENDING"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldReturnManualReviewHistory() throws Exception {
        when(manualReviewService.getHistory("tx-review-1001")).thenReturn(new ManualReviewHistoryResponse(
                "tx-review-1001",
                List.of(new ManualReviewActionResponse(
                        "APPROVE",
                        "REVIEW",
                        "APPROVE",
                        "Lautaro Giaroli",
                        "Trusted merchant after verification",
                        LocalDateTime.of(2026, 4, 15, 16, 30)
                ))
        ));

        mockMvc.perform(get("/api/v1/fraud/reviews/tx-review-1001/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("tx-review-1001"))
                .andExpect(jsonPath("$.actions[0].actionType").value("APPROVE"))
                .andExpect(jsonPath("$.actions[0].newFinalDecision").value("APPROVE"));
    }

    @Test
    void shouldApplyManualReviewAction() throws Exception {
        when(manualReviewService.applyAction(any(), any())).thenReturn(
                sampleQueueItem("tx-review-1001", "REVIEW", "APPROVE", "APPROVED")
        );

        mockMvc.perform(post("/api/v1/fraud/reviews/tx-review-1001/actions")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "actionType", "APPROVE",
                                "analystName", "Lautaro Giaroli",
                                "analystNotes", "False positive"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("tx-review-1001"))
                .andExpect(jsonPath("$.finalDecision").value("APPROVE"))
                .andExpect(jsonPath("$.reviewStatus").value("APPROVED"));
    }

    private ManualReviewQueueItemResponse sampleQueueItem(
            String transactionId,
            String decision,
            String finalDecision,
            String reviewStatus) {
        return new ManualReviewQueueItemResponse(
                transactionId,
                decision,
                finalDecision,
                reviewStatus,
                55,
                List.of("HIGH_AMOUNT", "NEW_DEVICE"),
                LocalDateTime.of(2026, 4, 15, 16, 0),
                null,
                14,
                null,
                null
        );
    }
}
