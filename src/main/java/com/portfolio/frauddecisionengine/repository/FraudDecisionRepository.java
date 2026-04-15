package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.FraudDecisionEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudDecisionRepository extends JpaRepository<FraudDecisionEntity, Long> {

    Optional<FraudDecisionEntity> findByTransactionId(String transactionId);

    Page<FraudDecisionEntity> findAllByOrderByEvaluatedAtDesc(Pageable pageable);

    Page<FraudDecisionEntity> findAllByReviewStatusOrderByEvaluatedAtDesc(String reviewStatus, Pageable pageable);
}

