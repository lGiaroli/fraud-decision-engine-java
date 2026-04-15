package com.portfolio.frauddecisionengine.config;

import com.portfolio.frauddecisionengine.entity.BlacklistedIpEntity;
import com.portfolio.frauddecisionengine.entity.DecisionThresholdConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.KnownDeviceEntity;
import com.portfolio.frauddecisionengine.entity.RuleConfigurationEntity;
import com.portfolio.frauddecisionengine.repository.BlacklistedIpRepository;
import com.portfolio.frauddecisionengine.repository.DecisionThresholdConfigurationRepository;
import com.portfolio.frauddecisionengine.repository.KnownDeviceRepository;
import com.portfolio.frauddecisionengine.repository.RuleConfigurationRepository;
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

    @Bean
    ApplicationRunner seedData(
            BlacklistedIpRepository blacklistedIpRepository,
            KnownDeviceRepository knownDeviceRepository,
            DecisionThresholdConfigurationRepository decisionThresholdConfigurationRepository,
            RuleConfigurationRepository ruleConfigurationRepository,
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
}
