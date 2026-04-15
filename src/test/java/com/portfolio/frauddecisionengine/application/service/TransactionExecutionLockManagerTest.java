package com.portfolio.frauddecisionengine.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class TransactionExecutionLockManagerTest {

    @Test
    void shouldSerializeExecutionForSameTransactionId() throws Exception {
        TransactionExecutionLockManager lockManager = new TransactionExecutionLockManager();
        AtomicInteger activeExecutions = new AtomicInteger();
        AtomicInteger maxConcurrentExecutions = new AtomicInteger();
        CountDownLatch startLatch = new CountDownLatch(1);

        ExecutorService executorService = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executorService.submit(() -> {
                await(startLatch);
                lockManager.executeWithLock("tx-1", () -> {
                    runCriticalSection(activeExecutions, maxConcurrentExecutions);
                    return null;
                });
            });

            Future<?> second = executorService.submit(() -> {
                await(startLatch);
                lockManager.executeWithLock("tx-1", () -> {
                    runCriticalSection(activeExecutions, maxConcurrentExecutions);
                    return null;
                });
            });

            startLatch.countDown();

            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
        } finally {
            executorService.shutdownNow();
        }

        assertThat(maxConcurrentExecutions.get()).isEqualTo(1);
    }

    private void runCriticalSection(AtomicInteger activeExecutions, AtomicInteger maxConcurrentExecutions) {
        int currentExecutions = activeExecutions.incrementAndGet();
        maxConcurrentExecutions.accumulateAndGet(currentExecutions, Math::max);
        try {
            Thread.sleep(150);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Test execution interrupted", exception);
        } finally {
            activeExecutions.decrementAndGet();
        }
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Test execution interrupted", exception);
        }
    }
}
