package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.DecisionFlowConfigurationEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionFlowConfigurationRepository extends JpaRepository<DecisionFlowConfigurationEntity, Long> {

    Optional<DecisionFlowConfigurationEntity> findByActiveTrue();

    Optional<DecisionFlowConfigurationEntity> findByFlowIdAndFlowVersion(String flowId, int flowVersion);

    boolean existsByFlowIdAndFlowVersion(String flowId, int flowVersion);

    List<DecisionFlowConfigurationEntity> findAllByOrderByFlowIdAscFlowVersionDesc();

    List<DecisionFlowConfigurationEntity> findAllByFlowIdOrderByFlowVersionDesc(String flowId);
}
