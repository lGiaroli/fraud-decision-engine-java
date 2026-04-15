package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.dto.FraudDecisionPageResponse;
import com.portfolio.frauddecisionengine.dto.FraudDecisionResponse;
import com.portfolio.frauddecisionengine.exception.ResourceNotFoundException;
import com.portfolio.frauddecisionengine.mapper.FraudDecisionMapper;
import com.portfolio.frauddecisionengine.repository.FraudDecisionRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FraudDecisionQueryService {

    private final FraudDecisionRepository fraudDecisionRepository;
    private final FraudDecisionMapper fraudDecisionMapper;

    public FraudDecisionQueryService(
            FraudDecisionRepository fraudDecisionRepository,
            FraudDecisionMapper fraudDecisionMapper) {
        this.fraudDecisionRepository = fraudDecisionRepository;
        this.fraudDecisionMapper = fraudDecisionMapper;
    }

    public FraudDecisionResponse getByTransactionId(String transactionId) {
        return fraudDecisionRepository.findByTransactionId(transactionId.trim())
                .map(fraudDecisionMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fraud decision for transactionId '%s' was not found".formatted(transactionId)));
    }

    public FraudDecisionPageResponse getAll(Pageable pageable) {
        return fraudDecisionMapper.toPageResponse(
                fraudDecisionRepository.findAllByOrderByEvaluatedAtDesc(pageable)
        );
    }
}

