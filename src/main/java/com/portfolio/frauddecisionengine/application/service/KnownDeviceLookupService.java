package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.entity.KnownDeviceEntity;
import com.portfolio.frauddecisionengine.repository.KnownDeviceRepository;
import java.time.LocalDateTime;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KnownDeviceLookupService {

    private final KnownDeviceRepository knownDeviceRepository;

    public KnownDeviceLookupService(KnownDeviceRepository knownDeviceRepository) {
        this.knownDeviceRepository = knownDeviceRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "knownDeviceExists", key = "#userId + '::' + #deviceId", sync = true)
    public boolean isKnownDevice(String userId, String deviceId) {
        return knownDeviceRepository.existsByUserIdAndDeviceId(userId, deviceId);
    }

    @Transactional
    @CachePut(cacheNames = "knownDeviceExists", key = "#userId + '::' + #deviceId")
    public boolean rememberKnownDevice(String userId, String deviceId, LocalDateTime firstSeenAt) {
        try {
            knownDeviceRepository.save(new KnownDeviceEntity(
                    null,
                    userId,
                    deviceId,
                    firstSeenAt
            ));
        } catch (DataIntegrityViolationException ignored) {
            return true;
        }
        return true;
    }
}
