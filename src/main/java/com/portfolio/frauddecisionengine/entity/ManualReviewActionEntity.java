package com.portfolio.frauddecisionengine.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "manual_review_actions", indexes = {
        @Index(name = "idx_manual_review_actions_transaction_created_at", columnList = "transaction_id, created_at")
})
public class ManualReviewActionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false, length = 64)
    private String transactionId;

    @Column(name = "action_type", nullable = false, length = 24)
    private String actionType;

    @Column(name = "previous_final_decision", nullable = false, length = 16)
    private String previousFinalDecision;

    @Column(name = "new_final_decision", nullable = false, length = 16)
    private String newFinalDecision;

    @Column(name = "analyst_name", nullable = false, length = 128)
    private String analystName;

    @Column(name = "analyst_notes", columnDefinition = "text")
    private String analystNotes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ManualReviewActionEntity() {
    }

    public ManualReviewActionEntity(
            Long id,
            String transactionId,
            String actionType,
            String previousFinalDecision,
            String newFinalDecision,
            String analystName,
            String analystNotes,
            LocalDateTime createdAt) {
        this.id = id;
        this.transactionId = transactionId;
        this.actionType = actionType;
        this.previousFinalDecision = previousFinalDecision;
        this.newFinalDecision = newFinalDecision;
        this.analystName = analystName;
        this.analystNotes = analystNotes;
        this.createdAt = createdAt;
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

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getPreviousFinalDecision() {
        return previousFinalDecision;
    }

    public void setPreviousFinalDecision(String previousFinalDecision) {
        this.previousFinalDecision = previousFinalDecision;
    }

    public String getNewFinalDecision() {
        return newFinalDecision;
    }

    public void setNewFinalDecision(String newFinalDecision) {
        this.newFinalDecision = newFinalDecision;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
