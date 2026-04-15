package com.portfolio.frauddecisionengine.repository;

import com.portfolio.frauddecisionengine.entity.KnownDeviceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnownDeviceRepository extends JpaRepository<KnownDeviceEntity, Long> {

    boolean existsByUserIdAndDeviceId(String userId, String deviceId);
}

