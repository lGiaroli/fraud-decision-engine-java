package com.portfolio.frauddecisionengine.mapper;

import com.portfolio.frauddecisionengine.domain.CustomerType;
import com.portfolio.frauddecisionengine.domain.TransactionData;
import com.portfolio.frauddecisionengine.domain.TransactionStatus;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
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
                normalize(request.ipAddress()),
                request.customerType() == null ? CustomerType.STANDARD : request.customerType(),
                normalizeDocumentFlags(request.documentFlags())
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
                transaction.customerType().name(),
                toPersistedDocumentFlags(transaction.documentFlags()),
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

    private Map<String, Boolean> normalizeDocumentFlags(Map<String, Boolean> documentFlags) {
        if (documentFlags == null || documentFlags.isEmpty()) {
            return Map.of();
        }

        return documentFlags.entrySet().stream()
                .filter(entry -> entry.getKey() != null && !entry.getKey().isBlank())
                .collect(Collectors.toMap(
                        entry -> entry.getKey().trim().toUpperCase(Locale.ROOT),
                        entry -> Boolean.TRUE.equals(entry.getValue()),
                        (left, right) -> right
                ));
    }

    private Map<String, String> toPersistedDocumentFlags(Map<String, Boolean> documentFlags) {
        return documentFlags.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> Boolean.toString(entry.getValue())
                ));
    }
}
