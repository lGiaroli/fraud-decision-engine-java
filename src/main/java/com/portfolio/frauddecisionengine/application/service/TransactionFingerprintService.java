package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.domain.TransactionData;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.stereotype.Service;

@Service
public class TransactionFingerprintService {

    public String createFingerprint(TransactionData transaction) {
        String canonicalPayload = String.join("|",
                transaction.transactionId(),
                transaction.userId(),
                transaction.amount().stripTrailingZeros().toPlainString(),
                transaction.currency(),
                transaction.merchantId(),
                transaction.channel(),
                transaction.country(),
                transaction.deviceId(),
                transaction.ipAddress()
        );

        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = messageDigest.digest(canonicalPayload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexHash = new StringBuilder();
            for (byte hashByte : hashBytes) {
                hexHash.append(String.format("%02x", hashByte));
            }
            return hexHash.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Could not create transaction fingerprint", exception);
        }
    }
}

