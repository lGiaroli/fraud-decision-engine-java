package com.portfolio.frauddecisionengine.mapper;

import com.portfolio.frauddecisionengine.domain.TransactionData;
import com.portfolio.frauddecisionengine.domain.TransactionStatus;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionData toDomain(FraudEvaluationRequest request) {
        return new TransactionData(
                normalize(request.transactionId()),
                normalize(request.userId()),
                request.amount(),
                normalizeUpper(request.currency()),
                normalize(request.merchantId()),
                normalizeUpper(request.channel()),
                normalizeUpper(request.country()),
                normalize(request.deviceId()),
                normalize(request.ipAddress())
        );
    }

    public TransactionEntity toEntity(
            TransactionData transaction,
            String requestHash,
            TransactionStatus status,
            LocalDateTime createdAt) {
        return new TransactionEntity(
                null,
                transaction.transactionId(),
                transaction.userId(),
                transaction.amount(),
                transaction.currency(),
                transaction.merchantId(),
                transaction.channel(),
                transaction.country(),
                transaction.deviceId(),
                transaction.ipAddress(),
                requestHash,
                status,
                createdAt
        );
    }

    private String normalize(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeUpper(String value) {
        String normalized = normalize(value);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }
}
