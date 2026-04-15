package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.BlacklistedIpEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlacklistedIpRepository extends JpaRepository<BlacklistedIpEntity, Long> {

    boolean existsByIpAddress(String ipAddress);
}

