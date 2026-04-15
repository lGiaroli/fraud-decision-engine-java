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
@Table(name = "configuration_change_audit", indexes = {
        @Index(name = "idx_configuration_change_audit_created_at", columnList = "created_at"),
        @Index(name = "idx_configuration_change_audit_target", columnList = "target_type, target_identifier, target_version")
})
public class ConfigurationChangeAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "target_type", nullable = false, length = 32)
    private String targetType;

    @Column(name = "action_type", nullable = false, length = 32)
    private String actionType;

    @Column(name = "target_identifier", nullable = false, length = 128)
    private String targetIdentifier;

    @Column(name = "target_version", nullable = false)
    private int targetVersion;

    @Column(name = "actor_name", nullable = false, length = 128)
    private String actorName;

    @Column(length = 512)
    private String notes;

    @Column(name = "previous_payload", columnDefinition = "text")
    private String previousPayload;

    @Column(name = "new_payload", columnDefinition = "text")
    private String newPayload;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ConfigurationChangeAuditEntity() {
    }

    public ConfigurationChangeAuditEntity(
            Long id,
            String targetType,
            String actionType,
            String targetIdentifier,
            int targetVersion,
            String actorName,
            String notes,
            String previousPayload,
            String newPayload,
            LocalDateTime createdAt) {
        this.id = id;
        this.targetType = targetType;
        this.actionType = actionType;
        this.targetIdentifier = targetIdentifier;
        this.targetVersion = targetVersion;
        this.actorName = actorName;
        this.notes = notes;
        this.previousPayload = previousPayload;
        this.newPayload = newPayload;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getTargetIdentifier() {
        return targetIdentifier;
    }

    public void setTargetIdentifier(String targetIdentifier) {
        this.targetIdentifier = targetIdentifier;
    }

    public int getTargetVersion() {
        return targetVersion;
    }

    public void setTargetVersion(int targetVersion) {
        this.targetVersion = targetVersion;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getPreviousPayload() {
        return previousPayload;
    }

    public void setPreviousPayload(String previousPayload) {
        this.previousPayload = previousPayload;
    }

    public String getNewPayload() {
        return newPayload;
    }

    public void setNewPayload(String newPayload) {
        this.newPayload = newPayload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
