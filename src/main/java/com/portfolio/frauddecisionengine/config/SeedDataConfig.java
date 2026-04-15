package com.portfolio.frauddecisionengine.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.entity.BlacklistedIpEntity;
import com.portfolio.frauddecisionengine.entity.DecisionFlowConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.DecisionThresholdConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.KnownDeviceEntity;
import com.portfolio.frauddecisionengine.entity.RuleConfigurationEntity;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionType;
import com.portfolio.frauddecisionengine.flow.DecisionFlowDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeType;
import com.portfolio.frauddecisionengine.flow.FlowDecisionStrategy;
import com.portfolio.frauddecisionengine.repository.DecisionFlowConfigurationRepository;
import com.portfolio.frauddecisionengine.repository.BlacklistedIpRepository;
import com.portfolio.frauddecisionengine.repository.DecisionThresholdConfigurationRepository;
import com.portfolio.frauddecisionengine.repository.KnownDeviceRepository;
import com.portfolio.frauddecisionengine.repository.RuleConfigurationRepository;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SeedDataConfig {

    private static final int DEFAULT_CONFIGURATION_VERSION = 1;
    private static final String DEFAULT_FLOW_ID = "customer-segment-fraud-flow";
    private static final int DEFAULT_FLOW_VERSION = 1;

    @Bean
    ApplicationRunner seedData(
            BlacklistedIpRepository blacklistedIpRepository,
            KnownDeviceRepository knownDeviceRepository,
            DecisionThresholdConfigurationRepository decisionThresholdConfigurationRepository,
            RuleConfigurationRepository ruleConfigurationRepository,
            DecisionFlowConfigurationRepository decisionFlowConfigurationRepository,
            ObjectMapper objectMapper,
            Clock clock) {
        return args -> {
            LocalDateTime now = LocalDateTime.now(clock);

            List<BlacklistedIpEntity> blacklistedIps = List.of(
                    new BlacklistedIpEntity(null, "10.10.10.10", "Known suspicious traffic pattern", now.minusDays(10)),
                    new BlacklistedIpEntity(null, "203.0.113.50", "Chargeback investigation list", now.minusDays(4))
            );

            for (BlacklistedIpEntity blacklistedIp : blacklistedIps) {
                if (!blacklistedIpRepository.existsByIpAddress(blacklistedIp.getIpAddress())) {
                    blacklistedIpRepository.save(blacklistedIp);
                }
            }

            List<KnownDeviceEntity> knownDevices = List.of(
                    new KnownDeviceEntity(null, "user-55", "dev-001", now.minusDays(30)),
                    new KnownDeviceEntity(null, "user-77", "dev-777", now.minusDays(7))
            );

            for (KnownDeviceEntity knownDevice : knownDevices) {
                if (!knownDeviceRepository.existsByUserIdAndDeviceId(knownDevice.getUserId(), knownDevice.getDeviceId())) {
                    knownDeviceRepository.save(knownDevice);
                }
            }

            if (!decisionThresholdConfigurationRepository.existsByConfigurationVersion(DEFAULT_CONFIGURATION_VERSION)) {
                decisionThresholdConfigurationRepository.save(new DecisionThresholdConfigurationEntity(
                        null,
                        DEFAULT_CONFIGURATION_VERSION,
                        40,
                        70,
                        true,
                        now
                ));
            }

            seedRuleConfiguration(ruleConfigurationRepository, now, "HIGH_AMOUNT", 30, Map.of(
                    "amountThreshold", "100000"
            ));
            seedRuleConfiguration(ruleConfigurationRepository, now, "NEW_DEVICE", 20, Map.of());
            seedRuleConfiguration(ruleConfigurationRepository, now, "FOREIGN_COUNTRY", 25, Map.of(
                    "homeCountry", "AR"
            ));
            seedRuleConfiguration(ruleConfigurationRepository, now, "RAPID_REPEAT_TRANSACTIONS", 30, Map.of(
                    "transactionCountThreshold", "3",
                    "lookbackMinutes", "5"
            ));
            seedRuleConfiguration(ruleConfigurationRepository, now, "BLACKLISTED_IP", 40, Map.of());
            seedRuleConfiguration(ruleConfigurationRepository, now, "MISSING_ATA_DOCUMENTATION", 45, Map.of(
                    "documentFlag", "ATA_DOCUMENTATION"
            ));

            if (!decisionFlowConfigurationRepository.existsByFlowIdAndFlowVersion(DEFAULT_FLOW_ID, DEFAULT_FLOW_VERSION)) {
                decisionFlowConfigurationRepository.save(new DecisionFlowConfigurationEntity(
                        null,
                        DEFAULT_FLOW_ID,
                        DEFAULT_FLOW_VERSION,
                        true,
                        serializeDefaultDecisionFlow(objectMapper),
                        now
                ));
            }
        };
    }

    private void seedRuleConfiguration(
            RuleConfigurationRepository ruleConfigurationRepository,
            LocalDateTime now,
            String reasonCode,
            int weight,
            Map<String, String> parameters) {
        if (!ruleConfigurationRepository.existsByReasonCodeAndConfigurationVersion(reasonCode, DEFAULT_CONFIGURATION_VERSION)) {
            ruleConfigurationRepository.save(new RuleConfigurationEntity(
                    null,
                    reasonCode,
                    DEFAULT_CONFIGURATION_VERSION,
                    true,
                    weight,
                    parameters,
                    now
            ));
        }
    }

    private String serializeDefaultDecisionFlow(ObjectMapper objectMapper) {
        DecisionFlowDefinition definition = new DecisionFlowDefinition(
                DEFAULT_FLOW_ID,
                DEFAULT_FLOW_VERSION,
                "customer-segment-router",
                List.of(
                        new DecisionFlowNodeDefinition(
                                "customer-segment-router",
                                DecisionFlowNodeType.BRANCH,
                                new DecisionFlowConditionDefinition(
                                        DecisionFlowConditionType.CUSTOMER_TYPE_EQUALS,
                                        "customerType",
                                        "ATA"
                                ),
                                "ata-document-rules",
                                "base-risk-rules",
                                List.of(),
                                null,
                                null
                        ),
                        new DecisionFlowNodeDefinition(
                                "ata-document-rules",
                                DecisionFlowNodeType.RULE_SET,
                                null,
                                null,
                                null,
                                List.of(ReasonCode.MISSING_ATA_DOCUMENTATION),
                                "base-risk-rules",
                                null
                        ),
                        new DecisionFlowNodeDefinition(
                                "base-risk-rules",
                                DecisionFlowNodeType.RULE_SET,
                                null,
                                null,
                                null,
                                List.of(
                                        ReasonCode.HIGH_AMOUNT,
                                        ReasonCode.NEW_DEVICE,
                                        ReasonCode.FOREIGN_COUNTRY,
                                        ReasonCode.RAPID_REPEAT_TRANSACTIONS,
                                        ReasonCode.BLACKLISTED_IP
                                ),
                                "score-decision",
                                null
                        ),
                        new DecisionFlowNodeDefinition(
                                "score-decision",
                                DecisionFlowNodeType.DECISION,
                                null,
                                null,
                                null,
                                List.of(),
                                null,
                                FlowDecisionStrategy.SCORE_THRESHOLDS
                        )
                )
        );

        try {
            return objectMapper.writeValueAsString(definition);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize default decision flow", exception);
        }
    }
}
