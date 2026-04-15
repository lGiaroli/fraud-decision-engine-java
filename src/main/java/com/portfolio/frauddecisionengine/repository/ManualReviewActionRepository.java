package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.ManualReviewActionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ManualReviewActionRepository extends JpaRepository<ManualReviewActionEntity, Long> {

    List<ManualReviewActionEntity> findAllByTransactionIdOrderByCreatedAtDesc(String transactionId);
}
