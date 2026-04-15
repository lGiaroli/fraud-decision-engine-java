package com.portfolio.frauddecisionengine.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "decision_flow_configurations", indexes = {
        @Index(name = "idx_decision_flow_configurations_id_version", columnList = "flow_id, flow_version", unique = true),
        @Index(name = "idx_decision_flow_configurations_active", columnList = "active")
})
public class DecisionFlowConfigurationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flow_id", nullable = false, length = 128)
    private String flowId;

    @Column(name = "flow_version", nullable = false)
    private int flowVersion;

    @Column(nullable = false)
    private boolean active;

    @Lob
    @Column(name = "definition_json", nullable = false)
    private String definitionJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public DecisionFlowConfigurationEntity() {
    }

    public DecisionFlowConfigurationEntity(
            Long id,
            String flowId,
            int flowVersion,
            boolean active,
            String definitionJson,
            LocalDateTime createdAt) {
        this.id = id;
        this.flowId = flowId;
        this.flowVersion = flowVersion;
        this.active = active;
        this.definitionJson = definitionJson;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getDefinitionJson() {
        return definitionJson;
    }

    public void setDefinitionJson(String definitionJson) {
        this.definitionJson = definitionJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
