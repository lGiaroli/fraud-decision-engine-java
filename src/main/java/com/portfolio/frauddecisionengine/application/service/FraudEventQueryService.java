package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.dto.FraudEventPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudEventResponse;
import com.portfolio.frauddecisionengine.event.EventAggregateType;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import com.portfolio.frauddecisionengine.exception.ResourceNotFoundException;
import com.portfolio.frauddecisionengine.mapper.FraudEventMapper;
import com.portfolio.frauddecisionengine.repository.FraudEventRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FraudEventQueryService {

    private final FraudEventRepository fraudEventRepository;
    private final FraudEventMapper fraudEventMapper;

    public FraudEventQueryService(
            FraudEventRepository fraudEventRepository,
            FraudEventMapper fraudEventMapper) {
        this.fraudEventRepository = fraudEventRepository;
        this.fraudEventMapper = fraudEventMapper;
    }

    public FraudEventResponse getByEventId(String eventId) {
        return fraudEventRepository.findByEventId(eventId.trim())
                .map(fraudEventMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fraud event '%s' was not found".formatted(eventId)));
    }

    public FraudEventResponse getLatestTransactionEvent(String transactionId) {
        return fraudEventRepository.findTopByAggregateTypeAndAggregateIdOrderByCreatedAtDesc(
                        EventAggregateType.TRANSACTION,
                        transactionId.trim())
                .map(fraudEventMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fraud event for transactionId '%s' was not found".formatted(transactionId)));
    }

    public FraudEventPageResponse getAll(EventPublicationStatus status, Pageable pageable) {
        if (status == null) {
            return fraudEventMapper.toPageResponse(fraudEventRepository.findAllByOrderByCreatedAtDesc(pageable));
        }

        return fraudEventMapper.toPageResponse(
                fraudEventRepository.findAllByPublicationStatusOrderByCreatedAtDesc(status, pageable)
        );
    }
}
