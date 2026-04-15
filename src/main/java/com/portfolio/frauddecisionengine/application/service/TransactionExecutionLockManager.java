package com.portfolio.frauddecisionengine.application.service;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
public class TransactionExecutionLockManager {

    private static final int STRIPE_COUNT = 256;

    private final ReentrantLock[] stripedLocks;

    public TransactionExecutionLockManager() {
        this.stripedLocks = new ReentrantLock[STRIPE_COUNT];
        for (int index = 0; index < STRIPE_COUNT; index++) {
            stripedLocks[index] = new ReentrantLock();
        }
    }

    public <T> T executeWithLock(String transactionId, Supplier<T> action) {
        ReentrantLock lock = stripedLocks[Math.floorMod(transactionId.hashCode(), STRIPE_COUNT)];
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}

