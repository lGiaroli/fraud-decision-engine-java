package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.entity.DecisionThresholdConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.RuleConfigurationEntity;
import com.portfolio.frauddecisionengine.exception.ConfigurationNotFoundException;
import com.portfolio.frauddecisionengine.mapper.FraudConfigurationMapper;
import com.portfolio.frauddecisionengine.repository.DecisionThresholdConfigurationRepository;
import com.portfolio.frauddecisionengine.repository.RuleConfigurationRepository;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FraudConfigurationService {

    private final DecisionThresholdConfigurationRepository decisionThresholdConfigurationRepository;
    private final RuleConfigurationRepository ruleConfigurationRepository;
    private final FraudConfigurationMapper fraudConfigurationMapper;

    public FraudConfigurationService(
            DecisionThresholdConfigurationRepository decisionThresholdConfigurationRepository,
            RuleConfigurationRepository ruleConfigurationRepository,
            FraudConfigurationMapper fraudConfigurationMapper) {
        this.decisionThresholdConfigurationRepository = decisionThresholdConfigurationRepository;
        this.ruleConfigurationRepository = ruleConfigurationRepository;
        this.fraudConfigurationMapper = fraudConfigurationMapper;
    }

    @Cacheable(cacheNames = "activeFraudConfiguration", key = "'active'", sync = true)
    public ActiveFraudConfiguration getActiveConfiguration() {
        DecisionThresholdConfigurationEntity thresholdsEntity = decisionThresholdConfigurationRepository.findByActiveTrue()
                .orElseThrow(() -> new ConfigurationNotFoundException("No active decision threshold configuration found"));

        List<RuleConfigurationEntity> ruleEntities = ruleConfigurationRepository
                .findAllByConfigurationVersionOrderByReasonCodeAsc(thresholdsEntity.getConfigurationVersion());

        if (ruleEntities.isEmpty()) {
            throw new ConfigurationNotFoundException(
                    "No rule configuration found for version %s".formatted(thresholdsEntity.getConfigurationVersion()));
        }

        return fraudConfigurationMapper.toActiveConfiguration(thresholdsEntity, ruleEntities);
    }

    @CacheEvict(cacheNames = "activeFraudConfiguration", allEntries = true)
    public void clearActiveConfigurationCache() {
    }
}
