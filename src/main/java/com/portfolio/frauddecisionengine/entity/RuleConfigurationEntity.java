package com.portfolio.frauddecisionengine.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "rule_configurations", indexes = {
        @Index(name = "idx_rule_configurations_reason_version", columnList = "reason_code, configuration_version", unique = true),
        @Index(name = "idx_rule_configurations_version", columnList = "configuration_version")
})
public class RuleConfigurationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reason_code", nullable = false, length = 64)
    private String reasonCode;

    @Column(name = "configuration_version", nullable = false)
    private int configurationVersion;

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false)
    private int weight;

    @Lob
    @Convert(converter = StringMapConverter.class)
    @Column(nullable = false)
    private Map<String, String> parameters;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public RuleConfigurationEntity() {
    }

    public RuleConfigurationEntity(
            Long id,
            String reasonCode,
            int configurationVersion,
            boolean enabled,
            int weight,
            Map<String, String> parameters,
            LocalDateTime createdAt) {
        this.id = id;
        this.reasonCode = reasonCode;
        this.configurationVersion = configurationVersion;
        this.enabled = enabled;
        this.weight = weight;
        this.parameters = parameters;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReasonCode() {
        return reasonCode;
    }

    public void setReasonCode(String reasonCode) {
        this.reasonCode = reasonCode;
    }

    public int getConfigurationVersion() {
        return configurationVersion;
    }

    public void setConfigurationVersion(int configurationVersion) {
        this.configurationVersion = configurationVersion;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public Map<String, String> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, String> parameters) {
        this.parameters = parameters;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

