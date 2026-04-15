package com.portfolio.frauddecisionengine.mapper;

import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.DecisionThresholdConfiguration;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.entity.DecisionThresholdConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.RuleConfigurationEntity;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class FraudConfigurationMapper {

    public DecisionThresholdConfiguration toDomain(DecisionThresholdConfigurationEntity entity) {
        return new DecisionThresholdConfiguration(
                entity.getConfigurationVersion(),
                entity.getReviewThreshold(),
                entity.getRejectThreshold()
        );
    }

    public RuleConfiguration toDomain(RuleConfigurationEntity entity) {
        return new RuleConfiguration(
                ReasonCode.valueOf(entity.getReasonCode()),
                entity.getConfigurationVersion(),
                entity.isEnabled(),
                entity.getWeight(),
                entity.getParameters()
        );
    }

    public ActiveFraudConfiguration toActiveConfiguration(
            DecisionThresholdConfigurationEntity thresholdsEntity,
            List<RuleConfigurationEntity> ruleEntities) {
        DecisionThresholdConfiguration thresholds = toDomain(thresholdsEntity);
        Map<ReasonCode, RuleConfiguration> rules = ruleEntities.stream()
                .map(this::toDomain)
                .collect(Collectors.toMap(RuleConfiguration::reasonCode, Function.identity()));

        return new ActiveFraudConfiguration(
                thresholds.configurationVersion(),
                thresholds,
                rules
        );
    }
}
