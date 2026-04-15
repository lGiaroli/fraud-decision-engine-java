package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.DecisionThresholdConfigurationEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionThresholdConfigurationRepository extends JpaRepository<DecisionThresholdConfigurationEntity, Long> {

    boolean existsByConfigurationVersion(int configurationVersion);

    Optional<DecisionThresholdConfigurationEntity> findByConfigurationVersion(int configurationVersion);

    Optional<DecisionThresholdConfigurationEntity> findByActiveTrue();

    List<DecisionThresholdConfigurationEntity> findAllByOrderByConfigurationVersionDesc();
}

