package com.portfolio.frauddecisionengine.audit;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.domain.FraudDecisionAudit;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import com.portfolio.frauddecisionengine.domain.TransactionData;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FraudAuditService {

    private static final Logger log = LoggerFactory.getLogger(FraudAuditService.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public FraudAuditService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void logRequestReceived(TransactionData transaction) {
        log.atInfo()
                .addKeyValue("event", "fraud_evaluation_received")
                .addKeyValue("transactionId", transaction.transactionId())
                .addKeyValue("userId", transaction.userId())
                .addKeyValue("payload", toStructuredMap(transaction))
                .log("fraud evaluation request received");
    }

    public void logEvaluationCompleted(FraudAssessment assessment, FraudDecisionAudit audit, Long eventId) {
        log.atInfo()
                .addKeyValue("event", "fraud_evaluation_completed")
                .addKeyValue("transactionId", assessment.transactionId())
                .addKeyValue("configurationVersion", assessment.configurationVersion())
                .addKeyValue("flowId", assessment.flowId())
                .addKeyValue("flowVersion", assessment.flowVersion())
                .addKeyValue("decision", assessment.decision().name())
                .addKeyValue("riskScore", assessment.riskScore())
                .addKeyValue("evaluationTimeMs", assessment.evaluationTimeMs())
                .addKeyValue("eventId", eventId)
                .addKeyValue("audit", toStructuredMap(audit))
                .log("fraud evaluation completed");
    }

    public void logEvaluationReplayed(FraudAssessment assessment) {
        log.atInfo()
                .addKeyValue("event", "fraud_evaluation_replayed")
                .addKeyValue("transactionId", assessment.transactionId())
                .addKeyValue("configurationVersion", assessment.configurationVersion())
                .addKeyValue("flowId", assessment.flowId())
                .addKeyValue("flowVersion", assessment.flowVersion())
                .addKeyValue("decision", assessment.decision().name())
                .addKeyValue("riskScore", assessment.riskScore())
                .addKeyValue("evaluatedAt", assessment.evaluatedAt())
                .addKeyValue("evaluationTimeMs", assessment.evaluationTimeMs())
                .log("fraud evaluation replayed");
    }

    public void logSlowRule(String transactionId, RuleEvaluationTrace trace, long slowThresholdMs) {
        log.atWarn()
                .addKeyValue("event", "fraud_slow_rule_detected")
                .addKeyValue("transactionId", transactionId)
                .addKeyValue("rule", trace.reasonCode().name())
                .addKeyValue("configurationVersion", trace.configurationVersion())
                .addKeyValue("executionTimeMicros", trace.executionTimeMicros())
                .addKeyValue("slowThresholdMs", slowThresholdMs)
                .log("slow fraud rule detected");
    }

    public void logSlowEvaluation(FraudAssessment assessment, FraudDecisionAudit audit, long slowThresholdMs) {
        log.atWarn()
                .addKeyValue("event", "fraud_slow_evaluation_detected")
                .addKeyValue("transactionId", assessment.transactionId())
                .addKeyValue("decision", assessment.decision().name())
                .addKeyValue("configurationVersion", assessment.configurationVersion())
                .addKeyValue("flowId", assessment.flowId())
                .addKeyValue("flowVersion", assessment.flowVersion())
                .addKeyValue("evaluationTimeMs", assessment.evaluationTimeMs())
                .addKeyValue("slowThresholdMs", slowThresholdMs)
                .addKeyValue("audit", toStructuredMap(audit))
                .log("slow fraud evaluation detected");
    }

    private Map<String, Object> toStructuredMap(Object value) {
        return objectMapper.convertValue(value, MAP_TYPE);
    }
}
