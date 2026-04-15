package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.event.EventAggregateType;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudEventRepository extends JpaRepository<FraudEventEntity, Long> {

    Optional<FraudEventEntity> findByEventId(String eventId);

    Optional<FraudEventEntity> findTopByAggregateTypeAndAggregateIdOrderByCreatedAtDesc(
            EventAggregateType aggregateType,
            String aggregateId);

    Page<FraudEventEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<FraudEventEntity> findAllByPublicationStatusOrderByCreatedAtDesc(
            EventPublicationStatus publicationStatus,
            Pageable pageable);

    Page<FraudEventEntity> findAllByPublicationStatusOrderByCreatedAtAsc(
            EventPublicationStatus publicationStatus,
            Pageable pageable);
}
