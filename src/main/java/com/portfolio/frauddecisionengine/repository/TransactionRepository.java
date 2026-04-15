package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<TransactionEntity, Long> {

    boolean existsByTransactionId(String transactionId);

    Optional<TransactionEntity> findByTransactionId(String transactionId);

    long countByUserIdAndCreatedAtAfter(String userId, LocalDateTime cutoff);
}
