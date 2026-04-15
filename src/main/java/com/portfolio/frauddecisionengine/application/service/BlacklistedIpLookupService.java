package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.repository.BlacklistedIpRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BlacklistedIpLookupService {

    private final BlacklistedIpRepository blacklistedIpRepository;

    public BlacklistedIpLookupService(BlacklistedIpRepository blacklistedIpRepository) {
        this.blacklistedIpRepository = blacklistedIpRepository;
    }

    @Cacheable(cacheNames = "blacklistedIpExists", key = "#ipAddress", sync = true)
    public boolean isBlacklisted(String ipAddress) {
        return blacklistedIpRepository.existsByIpAddress(ipAddress);
    }
}
