package com.portfolio.frauddecisionengine.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.frauddecisionengine.entity.DecisionFlowConfigurationEntity;
import com.portfolio.frauddecisionengine.exception.ConfigurationNotFoundException;
import com.portfolio.frauddecisionengine.exception.InvalidDecisionFlowConfigurationException;
import com.portfolio.frauddecisionengine.flow.ActiveDecisionFlow;
import com.portfolio.frauddecisionengine.flow.DecisionFlowDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeDefinition;
import com.portfolio.frauddecisionengine.repository.DecisionFlowConfigurationRepository;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DecisionFlowConfigurationService {

    private final DecisionFlowConfigurationRepository decisionFlowConfigurationRepository;
    private final ObjectMapper objectMapper;

    public DecisionFlowConfigurationService(
            DecisionFlowConfigurationRepository decisionFlowConfigurationRepository,
            ObjectMapper objectMapper) {
        this.decisionFlowConfigurationRepository = decisionFlowConfigurationRepository;
        this.objectMapper = objectMapper;
    }

    @Cacheable(cacheNames = "activeDecisionFlow", key = "'active'", sync = true)
    public ActiveDecisionFlow getActiveFlow() {
        DecisionFlowConfigurationEntity entity = decisionFlowConfigurationRepository.findByActiveTrue()
                .orElseThrow(() -> new ConfigurationNotFoundException("No active decision flow configuration found"));

        return toActiveFlow(entity);
    }

    @CacheEvict(cacheNames = "activeDecisionFlow", allEntries = true)
    public void clearActiveDecisionFlowCache() {
    }

    private ActiveDecisionFlow toActiveFlow(DecisionFlowConfigurationEntity entity) {
        DecisionFlowDefinition definition;
        try {
            definition = objectMapper.readValue(entity.getDefinitionJson(), DecisionFlowDefinition.class);
        } catch (JsonProcessingException exception) {
            throw new InvalidDecisionFlowConfigurationException(
                    "Could not parse decision flow '%s' version %s"
                            .formatted(entity.getFlowId(), entity.getFlowVersion()),
                    exception
            );
        }

        if (!entity.getFlowId().equals(definition.flowId())) {
            throw new InvalidDecisionFlowConfigurationException(
                    "Decision flow id mismatch between row '%s' and JSON '%s'"
                            .formatted(entity.getFlowId(), definition.flowId()));
        }

        if (entity.getFlowVersion() != definition.flowVersion()) {
            throw new InvalidDecisionFlowConfigurationException(
                    "Decision flow version mismatch between row '%s' and JSON '%s'"
                            .formatted(entity.getFlowVersion(), definition.flowVersion()));
        }

        Map<String, DecisionFlowNodeDefinition> nodes = definition.nodes().stream()
                .collect(Collectors.toMap(DecisionFlowNodeDefinition::nodeId, Function.identity()));

        if (!nodes.containsKey(definition.startNodeId())) {
            throw new InvalidDecisionFlowConfigurationException(
                    "Decision flow '%s' version %s has unknown start node '%s'"
                            .formatted(definition.flowId(), definition.flowVersion(), definition.startNodeId()));
        }

        return new ActiveDecisionFlow(
                definition.flowId(),
                definition.flowVersion(),
                definition.startNodeId(),
                nodes
        );
    }
}
