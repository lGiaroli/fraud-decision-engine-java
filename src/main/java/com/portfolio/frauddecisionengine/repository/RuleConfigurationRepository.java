package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.RuleConfigurationEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleConfigurationRepository extends JpaRepository<RuleConfigurationEntity, Long> {

    boolean existsByReasonCodeAndConfigurationVersion(String reasonCode, int configurationVersion);

    List<RuleConfigurationEntity> findAllByConfigurationVersionOrderByReasonCodeAsc(int configurationVersion);
}

