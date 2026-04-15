package com.portfolio.frauddecisionengine.entity;

import com.portfolio.frauddecisionengine.event.EventAggregateType;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "fraud_events", indexes = {
        @Index(name = "idx_fraud_events_created_at", columnList = "created_at"),
        @Index(name = "idx_fraud_events_publication_status_created_at", columnList = "publication_status,created_at"),
        @Index(name = "idx_fraud_events_aggregate_id", columnList = "aggregate_id")
})
public class FraudEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "aggregate_type", nullable = false, length = 32)
    private EventAggregateType aggregateType;

    @Column(name = "aggregate_id", nullable = false, length = 128)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private Integer eventVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "publication_status", nullable = false, length = 16)
    private EventPublicationStatus publicationStatus;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "publish_attempts", nullable = false)
    private Integer publishAttempts;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public FraudEventEntity() {
    }

    public FraudEventEntity(
            Long id,
            String eventId,
            EventAggregateType aggregateType,
            String aggregateId,
            String eventType,
            Integer eventVersion,
            EventPublicationStatus publicationStatus,
            String payload,
            Integer publishAttempts,
            String lastError,
            LocalDateTime occurredAt,
            LocalDateTime publishedAt,
            LocalDateTime createdAt) {
        this.id = id;
        this.eventId = eventId;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.publicationStatus = publicationStatus;
        this.payload = payload;
        this.publishAttempts = publishAttempts;
        this.lastError = lastError;
        this.occurredAt = occurredAt;
        this.publishedAt = publishedAt;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public EventAggregateType getAggregateType() {
        return aggregateType;
    }

    public void setAggregateType(EventAggregateType aggregateType) {
        this.aggregateType = aggregateType;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public void setAggregateId(String aggregateId) {
        this.aggregateId = aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public Integer getEventVersion() {
        return eventVersion;
    }

    public void setEventVersion(Integer eventVersion) {
        this.eventVersion = eventVersion;
    }

    public EventPublicationStatus getPublicationStatus() {
        return publicationStatus;
    }

    public void setPublicationStatus(EventPublicationStatus publicationStatus) {
        this.publicationStatus = publicationStatus;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public Integer getPublishAttempts() {
        return publishAttempts;
    }

    public void setPublishAttempts(Integer publishAttempts) {
        this.publishAttempts = publishAttempts;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void markPublished(LocalDateTime publishedAt) {
        this.publicationStatus = EventPublicationStatus.PUBLISHED;
        this.publishAttempts = this.publishAttempts + 1;
        this.publishedAt = publishedAt;
        this.lastError = null;
    }

    public void markFailed(String errorMessage) {
        this.publicationStatus = EventPublicationStatus.FAILED;
        this.publishAttempts = this.publishAttempts + 1;
        this.lastError = errorMessage;
        this.publishedAt = null;
    }
}
