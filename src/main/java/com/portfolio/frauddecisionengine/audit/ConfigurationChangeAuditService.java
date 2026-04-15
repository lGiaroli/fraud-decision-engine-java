package com.portfolio.frauddecisionengine.audit;

import com.portfolio.frauddecisionengine.domain.ConfigurationAuditActionType;
import com.portfolio.frauddecisionengine.domain.ConfigurationAuditTargetType;
import com.portfolio.frauddecisionengine.entity.ConfigurationChangeAuditEntity;
import com.portfolio.frauddecisionengine.repository.ConfigurationChangeAuditRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfigurationChangeAuditService {

    private final ConfigurationChangeAuditRepository configurationChangeAuditRepository;
    private final FraudAuditService fraudAuditService;
    private final Clock clock;

    public ConfigurationChangeAuditService(
            ConfigurationChangeAuditRepository configurationChangeAuditRepository,
            FraudAuditService fraudAuditService,
            Clock clock) {
        this.configurationChangeAuditRepository = configurationChangeAuditRepository;
        this.fraudAuditService = fraudAuditService;
        this.clock = clock;
    }

    @Transactional
    public ConfigurationChangeAuditEntity recordChange(
            ConfigurationAuditTargetType targetType,
            ConfigurationAuditActionType actionType,
            String targetIdentifier,
            int targetVersion,
            String actorName,
            String notes,
            String previousPayload,
            String newPayload) {
        ConfigurationChangeAuditEntity entity = configurationChangeAuditRepository.save(new ConfigurationChangeAuditEntity(
                null,
                targetType.name(),
                actionType.name(),
                targetIdentifier,
                targetVersion,
                actorName,
                notes,
                previousPayload,
                newPayload,
                LocalDateTime.now(clock)
        ));

        fraudAuditService.logConfigurationChange(entity);
        return entity;
    }
}
