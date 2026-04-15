package com.portfolio.frauddecisionengine.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "fraud_decisions", indexes = {
        @Index(name = "idx_fraud_decisions_transaction_id", columnList = "transaction_id", unique = true),
        @Index(name = "idx_fraud_decisions_evaluated_at", columnList = "evaluated_at")
})
public class FraudDecisionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false, unique = true, length = 64)
    private String transactionId;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Column(name = "configuration_version", nullable = false)
    private int configurationVersion;

    @Column(name = "flow_id", nullable = false, length = 128)
    private String flowId;

    @Column(name = "flow_version", nullable = false)
    private int flowVersion;

    @Column(nullable = false, length = 16)
    private String decision;

    @Column(name = "final_decision", nullable = false, length = 16)
    private String finalDecision;

    @Column(name = "review_status", nullable = false, length = 24)
    private String reviewStatus;

    @Column(name = "review_action", length = 24)
    private String reviewAction;

    @Column(name = "analyst_name", length = 128)
    private String analystName;

    @Column(name = "analyst_notes", columnDefinition = "text")
    private String analystNotes;

    @Convert(converter = StringListConverter.class)
    @Column(nullable = false, length = 512)
    private List<String> reasons;

    @Column(name = "evaluated_at", nullable = false)
    private LocalDateTime evaluatedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "evaluation_time_ms", nullable = false)
    private long evaluationTimeMs;

    public FraudDecisionEntity() {
    }

    public FraudDecisionEntity(
            Long id,
            String transactionId,
            int riskScore,
            int configurationVersion,
            String flowId,
            int flowVersion,
            String decision,
            String finalDecision,
            String reviewStatus,
            String reviewAction,
            String analystName,
            String analystNotes,
            List<String> reasons,
            LocalDateTime evaluatedAt,
            LocalDateTime reviewedAt,
            long evaluationTimeMs) {
        this.id = id;
        this.transactionId = transactionId;
        this.riskScore = riskScore;
        this.configurationVersion = configurationVersion;
        this.flowId = flowId;
        this.flowVersion = flowVersion;
        this.decision = decision;
        this.finalDecision = finalDecision;
        this.reviewStatus = reviewStatus;
        this.reviewAction = reviewAction;
        this.analystName = analystName;
        this.analystNotes = analystNotes;
        this.reasons = reasons;
        this.evaluatedAt = evaluatedAt;
        this.reviewedAt = reviewedAt;
        this.evaluationTimeMs = evaluationTimeMs;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    public int getConfigurationVersion() {
        return configurationVersion;
    }

    public void setConfigurationVersion(int configurationVersion) {
        this.configurationVersion = configurationVersion;
    }

    public String getFlowId() {
        return flowId;
    }

    public void setFlowId(String flowId) {
        this.flowId = flowId;
    }

    public int getFlowVersion() {
        return flowVersion;
    }

    public void setFlowVersion(int flowVersion) {
        this.flowVersion = flowVersion;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getFinalDecision() {
        return finalDecision;
    }

    public void setFinalDecision(String finalDecision) {
        this.finalDecision = finalDecision;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getReviewAction() {
        return reviewAction;
    }

    public void setReviewAction(String reviewAction) {
        this.reviewAction = reviewAction;
    }

    public String getAnalystName() {
        return analystName;
    }

    public void setAnalystName(String analystName) {
        this.analystName = analystName;
    }

    public String getAnalystNotes() {
        return analystNotes;
    }

    public void setAnalystNotes(String analystNotes) {
        this.analystNotes = analystNotes;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }

    public LocalDateTime getEvaluatedAt() {
        return evaluatedAt;
    }

    public void setEvaluatedAt(LocalDateTime evaluatedAt) {
        this.evaluatedAt = evaluatedAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public long getEvaluationTimeMs() {
        return evaluationTimeMs;
    }

    public void setEvaluationTimeMs(long evaluationTimeMs) {
        this.evaluationTimeMs = evaluationTimeMs;
    }
}
