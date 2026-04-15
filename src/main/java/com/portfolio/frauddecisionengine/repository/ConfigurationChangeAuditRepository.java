package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.ConfigurationChangeAuditEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigurationChangeAuditRepository extends JpaRepository<ConfigurationChangeAuditEntity, Long> {

    Page<ConfigurationChangeAuditEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
