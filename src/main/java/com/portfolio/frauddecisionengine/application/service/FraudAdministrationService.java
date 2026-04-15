package com.portfolio.frauddecisionengine.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.audit.ConfigurationChangeAuditService;
import com.portfolio.frauddecisionengine.domain.ConfigurationAuditActionType;
import com.portfolio.frauddecisionengine.domain.ConfigurationAuditTargetType;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.dto.ActivateConfigurationVersionRequest;
import com.portfolio.frauddecisionengine.dto.ActivateDecisionFlowVersionRequest;
import com.portfolio.frauddecisionengine.dto.AdminConfigurationOverviewResponse;
import com.portfolio.frauddecisionengine.dto.ConfigurationChangeAuditResponse;
import com.portfolio.frauddecisionengine.dto.ConfigurationVersionSummaryResponse;
import com.portfolio.frauddecisionengine.dto.DecisionFlowVersionSummaryResponse;
import com.portfolio.frauddecisionengine.dto.EditableRuleConfigurationRequest;
import com.portfolio.frauddecisionengine.dto.SaveDecisionFlowVersionRequest;
import com.portfolio.frauddecisionengine.dto.SaveFraudConfigurationVersionRequest;
import com.portfolio.frauddecisionengine.entity.ConfigurationChangeAuditEntity;
import com.portfolio.frauddecisionengine.entity.DecisionFlowConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.DecisionThresholdConfigurationEntity;
import com.portfolio.frauddecisionengine.entity.RuleConfigurationEntity;
import com.portfolio.frauddecisionengine.exception.ConfigurationNotFoundException;
import com.portfolio.frauddecisionengine.exception.InvalidConfigurationChangeException;
import com.portfolio.frauddecisionengine.flow.DecisionFlowDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeDefinition;
import com.portfolio.frauddecisionengine.repository.ConfigurationChangeAuditRepository;
import com.portfolio.frauddecisionengine.repository.DecisionFlowConfigurationRepository;
import com.portfolio.frauddecisionengine.repository.DecisionThresholdConfigurationRepository;
import com.portfolio.frauddecisionengine.repository.RuleConfigurationRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudAdministrationService {

    private static final String CONFIGURATION_TARGET_ID = "fraud-config";

    private final DecisionThresholdConfigurationRepository decisionThresholdConfigurationRepository;
    private final RuleConfigurationRepository ruleConfigurationRepository;
    private final DecisionFlowConfigurationRepository decisionFlowConfigurationRepository;
    private final ConfigurationChangeAuditRepository configurationChangeAuditRepository;
    private final FraudConfigurationService fraudConfigurationService;
    private final FraudConfigurationQueryService fraudConfigurationQueryService;
    private final DecisionFlowConfigurationService decisionFlowConfigurationService;
    private final ConfigurationChangeAuditService configurationChangeAuditService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public FraudAdministrationService(
            DecisionThresholdConfigurationRepository decisionThresholdConfigurationRepository,
            RuleConfigurationRepository ruleConfigurationRepository,
            DecisionFlowConfigurationRepository decisionFlowConfigurationRepository,
            ConfigurationChangeAuditRepository configurationChangeAuditRepository,
            FraudConfigurationService fraudConfigurationService,
            FraudConfigurationQueryService fraudConfigurationQueryService,
            DecisionFlowConfigurationService decisionFlowConfigurationService,
            ConfigurationChangeAuditService configurationChangeAuditService,
            ObjectMapper objectMapper,
            Clock clock) {
        this.decisionThresholdConfigurationRepository = decisionThresholdConfigurationRepository;
        this.ruleConfigurationRepository = ruleConfigurationRepository;
        this.decisionFlowConfigurationRepository = decisionFlowConfigurationRepository;
        this.configurationChangeAuditRepository = configurationChangeAuditRepository;
        this.fraudConfigurationService = fraudConfigurationService;
        this.fraudConfigurationQueryService = fraudConfigurationQueryService;
        this.decisionFlowConfigurationService = decisionFlowConfigurationService;
        this.configurationChangeAuditService = configurationChangeAuditService;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AdminConfigurationOverviewResponse getOverview() {
        return new AdminConfigurationOverviewResponse(
                fraudConfigurationQueryService.getActiveConfiguration(),
                getActiveFlowDefinitionJson(),
                decisionThresholdConfigurationRepository.findAllByOrderByConfigurationVersionDesc().stream()
                        .map(entity -> new ConfigurationVersionSummaryResponse(
                                entity.getConfigurationVersion(),
                                entity.isActive(),
                                entity.getCreatedAt()
                        ))
                        .toList(),
                decisionFlowConfigurationRepository.findAllByOrderByFlowIdAscFlowVersionDesc().stream()
                        .map(entity -> new DecisionFlowVersionSummaryResponse(
                                entity.getFlowId(),
                                entity.getFlowVersion(),
                                entity.isActive(),
                                entity.getCreatedAt()
                        ))
                        .toList(),
                configurationChangeAuditRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 20)).stream()
                        .map(this::toAuditResponse)
                        .toList()
        );
    }

    @Transactional
    public AdminConfigurationOverviewResponse saveConfigurationVersion(SaveFraudConfigurationVersionRequest request) {
        validateThresholds(request.thresholds().reviewThreshold(), request.thresholds().rejectThreshold());
        validateRuleDrafts(request.rules());

        int nextVersion = decisionThresholdConfigurationRepository.findAllByOrderByConfigurationVersionDesc().stream()
                .mapToInt(DecisionThresholdConfigurationEntity::getConfigurationVersion)
                .max()
                .orElse(0) + 1;

        String previousPayload = writeJsonQuietly(fraudConfigurationQueryService.getActiveConfiguration());
        LocalDateTime now = LocalDateTime.now(clock);

        DecisionThresholdConfigurationEntity entity = new DecisionThresholdConfigurationEntity(
                null,
                nextVersion,
                request.thresholds().reviewThreshold(),
                request.thresholds().rejectThreshold(),
                request.activate(),
                now
        );

        if (request.activate()) {
            deactivateActiveThresholdIfNecessary();
        }
        decisionThresholdConfigurationRepository.save(entity);

        List<RuleConfigurationEntity> rules = request.rules().stream()
                .map(rule -> new RuleConfigurationEntity(
                        null,
                        rule.reasonCode().trim(),
                        nextVersion,
                        rule.enabled(),
                        rule.weight(),
                        rule.parameters() == null ? Map.of() : Map.copyOf(rule.parameters()),
                        now
                ))
                .toList();
        ruleConfigurationRepository.saveAll(rules);

        String newPayload = writeJsonQuietly(Map.of(
                "configurationVersion", nextVersion,
                "reviewThreshold", request.thresholds().reviewThreshold(),
                "rejectThreshold", request.thresholds().rejectThreshold(),
                "rules", request.rules()
        ));

        configurationChangeAuditService.recordChange(
                ConfigurationAuditTargetType.FRAUD_CONFIGURATION,
                ConfigurationAuditActionType.SAVE_VERSION,
                CONFIGURATION_TARGET_ID,
                nextVersion,
                request.actorName().trim(),
                request.notes(),
                previousPayload,
                newPayload
        );

        if (request.activate()) {
            fraudConfigurationService.clearActiveConfigurationCache();
            configurationChangeAuditService.recordChange(
                    ConfigurationAuditTargetType.FRAUD_CONFIGURATION,
                    ConfigurationAuditActionType.ACTIVATE_VERSION,
                    CONFIGURATION_TARGET_ID,
                    nextVersion,
                    request.actorName().trim(),
                    request.notes(),
                    previousPayload,
                    newPayload
            );
        }

        return getOverview();
    }

    @Transactional
    public AdminConfigurationOverviewResponse activateConfigurationVersion(
            int configurationVersion,
            ActivateConfigurationVersionRequest request) {
        DecisionThresholdConfigurationEntity entity = decisionThresholdConfigurationRepository
                .findByConfigurationVersion(configurationVersion)
                .orElseThrow(() -> new ConfigurationNotFoundException(
                        "Configuration version %s was not found".formatted(configurationVersion)));

        List<RuleConfigurationEntity> rules = ruleConfigurationRepository
                .findAllByConfigurationVersionOrderByReasonCodeAsc(configurationVersion);
        if (rules.isEmpty()) {
            throw new InvalidConfigurationChangeException(
                    "Configuration version %s has no rule definitions".formatted(configurationVersion));
        }

        String previousPayload = writeJsonQuietly(fraudConfigurationQueryService.getActiveConfiguration());
        if (!entity.isActive()) {
            deactivateActiveThresholdIfNecessary();
            entity.setActive(true);
            decisionThresholdConfigurationRepository.save(entity);
            fraudConfigurationService.clearActiveConfigurationCache();
        }

        String newPayload = writeJsonQuietly(Map.of(
                "configurationVersion", entity.getConfigurationVersion(),
                "reviewThreshold", entity.getReviewThreshold(),
                "rejectThreshold", entity.getRejectThreshold(),
                "rules", rules.stream().map(rule -> Map.of(
                        "reasonCode", rule.getReasonCode(),
                        "enabled", rule.isEnabled(),
                        "weight", rule.getWeight(),
                        "parameters", rule.getParameters()
                )).toList()
        ));

        configurationChangeAuditService.recordChange(
                ConfigurationAuditTargetType.FRAUD_CONFIGURATION,
                ConfigurationAuditActionType.ACTIVATE_VERSION,
                CONFIGURATION_TARGET_ID,
                configurationVersion,
                request.actorName().trim(),
                request.notes(),
                previousPayload,
                newPayload
        );

        return getOverview();
    }

    @Transactional
    public AdminConfigurationOverviewResponse saveDecisionFlowVersion(SaveDecisionFlowVersionRequest request) {
        DecisionFlowDefinition draftDefinition = parseDecisionFlowDefinition(request.definitionJson());
        validateDecisionFlowDefinition(draftDefinition);

        List<DecisionFlowConfigurationEntity> existingVersions = decisionFlowConfigurationRepository
                .findAllByFlowIdOrderByFlowVersionDesc(draftDefinition.flowId().trim());
        int nextVersion = existingVersions.stream()
                .mapToInt(DecisionFlowConfigurationEntity::getFlowVersion)
                .max()
                .orElse(0) + 1;

        DecisionFlowDefinition versionedDefinition = new DecisionFlowDefinition(
                draftDefinition.flowId().trim(),
                nextVersion,
                draftDefinition.startNodeId(),
                draftDefinition.nodes()
        );
        validateDecisionFlowDefinition(versionedDefinition);

        String previousPayload = getActiveFlowDefinitionJson();
        String serializedDefinition = writeJsonQuietly(versionedDefinition);
        LocalDateTime now = LocalDateTime.now(clock);

        if (request.activate()) {
            deactivateActiveFlowIfNecessary();
        }

        decisionFlowConfigurationRepository.save(new DecisionFlowConfigurationEntity(
                null,
                versionedDefinition.flowId(),
                versionedDefinition.flowVersion(),
                request.activate(),
                serializedDefinition,
                now
        ));

        configurationChangeAuditService.recordChange(
                ConfigurationAuditTargetType.DECISION_FLOW,
                ConfigurationAuditActionType.SAVE_VERSION,
                versionedDefinition.flowId(),
                versionedDefinition.flowVersion(),
                request.actorName().trim(),
                request.notes(),
                previousPayload,
                prettyJson(serializedDefinition)
        );

        if (request.activate()) {
            decisionFlowConfigurationService.clearActiveDecisionFlowCache();
            configurationChangeAuditService.recordChange(
                    ConfigurationAuditTargetType.DECISION_FLOW,
                    ConfigurationAuditActionType.ACTIVATE_VERSION,
                    versionedDefinition.flowId(),
                    versionedDefinition.flowVersion(),
                    request.actorName().trim(),
                    request.notes(),
                    previousPayload,
                    prettyJson(serializedDefinition)
            );
        }

        return getOverview();
    }

    @Transactional
    public AdminConfigurationOverviewResponse activateDecisionFlowVersion(
            String flowId,
            int flowVersion,
            ActivateDecisionFlowVersionRequest request) {
        DecisionFlowConfigurationEntity entity = decisionFlowConfigurationRepository
                .findByFlowIdAndFlowVersion(flowId.trim(), flowVersion)
                .orElseThrow(() -> new ConfigurationNotFoundException(
                        "Decision flow '%s' version %s was not found".formatted(flowId, flowVersion)));

        String previousPayload = getActiveFlowDefinitionJson();
        if (!entity.isActive()) {
            deactivateActiveFlowIfNecessary();
            entity.setActive(true);
            decisionFlowConfigurationRepository.save(entity);
            decisionFlowConfigurationService.clearActiveDecisionFlowCache();
        }

        configurationChangeAuditService.recordChange(
                ConfigurationAuditTargetType.DECISION_FLOW,
                ConfigurationAuditActionType.ACTIVATE_VERSION,
                entity.getFlowId(),
                entity.getFlowVersion(),
                request.actorName().trim(),
                request.notes(),
                previousPayload,
                prettyJson(entity.getDefinitionJson())
        );

        return getOverview();
    }

    private void validateThresholds(int reviewThreshold, int rejectThreshold) {
        if (rejectThreshold < reviewThreshold) {
            throw new InvalidConfigurationChangeException(
                    "Reject threshold must be greater than or equal to review threshold");
        }
    }

    private void validateRuleDrafts(List<EditableRuleConfigurationRequest> rules) {
        Set<String> seen = new HashSet<>();
        for (EditableRuleConfigurationRequest rule : rules) {
            String normalizedReasonCode = rule.reasonCode().trim().toUpperCase();
            try {
                ReasonCode.valueOf(normalizedReasonCode);
            } catch (IllegalArgumentException exception) {
                throw new InvalidConfigurationChangeException(
                        "Unsupported reason code '%s'".formatted(rule.reasonCode()));
            }

            if (!seen.add(normalizedReasonCode)) {
                throw new InvalidConfigurationChangeException(
                        "Duplicate reason code '%s' found in configuration draft".formatted(rule.reasonCode()));
            }
        }
    }

    private DecisionFlowDefinition parseDecisionFlowDefinition(String definitionJson) {
        try {
            return objectMapper.readValue(definitionJson, DecisionFlowDefinition.class);
        } catch (JsonProcessingException exception) {
            throw new InvalidConfigurationChangeException("Decision flow JSON could not be parsed");
        }
    }

    private void validateDecisionFlowDefinition(DecisionFlowDefinition definition) {
        if (definition.flowId() == null || definition.flowId().isBlank()) {
            throw new InvalidConfigurationChangeException("Decision flow id is required");
        }
        if (definition.startNodeId() == null || definition.startNodeId().isBlank()) {
            throw new InvalidConfigurationChangeException("Decision flow startNodeId is required");
        }
        if (definition.nodes() == null || definition.nodes().isEmpty()) {
            throw new InvalidConfigurationChangeException("Decision flow must contain at least one node");
        }

        Set<String> nodeIds = new HashSet<>();
        for (DecisionFlowNodeDefinition node : definition.nodes()) {
            if (node.nodeId() == null || node.nodeId().isBlank()) {
                throw new InvalidConfigurationChangeException("Every flow node must have a nodeId");
            }
            if (!nodeIds.add(node.nodeId())) {
                throw new InvalidConfigurationChangeException(
                        "Decision flow contains duplicate nodeId '%s'".formatted(node.nodeId()));
            }
        }

        if (!nodeIds.contains(definition.startNodeId())) {
            throw new InvalidConfigurationChangeException(
                    "Decision flow startNodeId '%s' does not exist in nodes".formatted(definition.startNodeId()));
        }

        for (DecisionFlowNodeDefinition node : definition.nodes()) {
            assertKnownNodeReference(node.onTrueNodeId(), nodeIds, node.nodeId(), "onTrueNodeId");
            assertKnownNodeReference(node.onFalseNodeId(), nodeIds, node.nodeId(), "onFalseNodeId");
            assertKnownNodeReference(node.nextNodeId(), nodeIds, node.nodeId(), "nextNodeId");
        }
    }

    private void assertKnownNodeReference(
            String targetNodeId,
            Set<String> nodeIds,
            String nodeId,
            String fieldName) {
        if (targetNodeId != null && !targetNodeId.isBlank() && !nodeIds.contains(targetNodeId)) {
            throw new InvalidConfigurationChangeException(
                    "Node '%s' references unknown %s '%s'".formatted(nodeId, fieldName, targetNodeId));
        }
    }

    private void deactivateActiveThresholdIfNecessary() {
        decisionThresholdConfigurationRepository.findByActiveTrue().ifPresent(active -> {
            active.setActive(false);
            decisionThresholdConfigurationRepository.save(active);
        });
    }

    private void deactivateActiveFlowIfNecessary() {
        decisionFlowConfigurationRepository.findByActiveTrue().ifPresent(active -> {
            active.setActive(false);
            decisionFlowConfigurationRepository.save(active);
        });
    }

    private String getActiveFlowDefinitionJson() {
        return decisionFlowConfigurationRepository.findByActiveTrue()
                .map(entity -> prettyJson(entity.getDefinitionJson()))
                .orElseThrow(() -> new ConfigurationNotFoundException("No active decision flow configuration found"));
    }

    private String writeJsonQuietly(Object value) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize configuration payload", exception);
        }
    }

    private String prettyJson(String json) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(objectMapper.readTree(json));
        } catch (JsonProcessingException exception) {
            return json;
        }
    }

    private ConfigurationChangeAuditResponse toAuditResponse(ConfigurationChangeAuditEntity entity) {
        return new ConfigurationChangeAuditResponse(
                Objects.requireNonNullElse(entity.getId(), 0L),
                entity.getTargetType(),
                entity.getActionType(),
                entity.getTargetIdentifier(),
                entity.getTargetVersion(),
                entity.getActorName(),
                entity.getNotes(),
                entity.getPreviousPayload(),
                entity.getNewPayload(),
                entity.getCreatedAt()
        );
    }
}
