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
@Table(name = "decision_threshold_configurations", indexes = {
        @Index(name = "idx_decision_threshold_configurations_version", columnList = "configuration_version", unique = true),
        @Index(name = "idx_decision_threshold_configurations_active", columnList = "active")
})
public class DecisionThresholdConfigurationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "configuration_version", nullable = false, unique = true)
    private int configurationVersion;

    @Column(name = "review_threshold", nullable = false)
    private int reviewThreshold;

    @Column(name = "reject_threshold", nullable = false)
    private int rejectThreshold;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public DecisionThresholdConfigurationEntity() {
    }

    public DecisionThresholdConfigurationEntity(
            Long id,
            int configurationVersion,
            int reviewThreshold,
            int rejectThreshold,
            boolean active,
            LocalDateTime createdAt) {
        this.id = id;
        this.configurationVersion = configurationVersion;
        this.reviewThreshold = reviewThreshold;
        this.rejectThreshold = rejectThreshold;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getConfigurationVersion() {
        return configurationVersion;
    }

    public void setConfigurationVersion(int configurationVersion) {
        this.configurationVersion = configurationVersion;
    }

    public int getReviewThreshold() {
        return reviewThreshold;
    }

    public void setReviewThreshold(int reviewThreshold) {
        this.reviewThreshold = reviewThreshold;
    }

    public int getRejectThreshold() {
        return rejectThreshold;
    }

    public void setRejectThreshold(int rejectThreshold) {
        this.rejectThreshold = rejectThreshold;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

