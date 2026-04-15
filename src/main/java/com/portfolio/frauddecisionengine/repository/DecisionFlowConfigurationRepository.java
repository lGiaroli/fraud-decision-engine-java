package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.DecisionFlowConfigurationEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionFlowConfigurationRepository extends JpaRepository<DecisionFlowConfigurationEntity, Long> {

    Optional<DecisionFlowConfigurationEntity> findByActiveTrue();

    boolean existsByFlowIdAndFlowVersion(String flowId, int flowVersion);
}
