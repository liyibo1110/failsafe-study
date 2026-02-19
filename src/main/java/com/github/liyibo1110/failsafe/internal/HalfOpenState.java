package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreaker;
import com.github.liyibo1110.failsafe.ExecutionContext;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author liyibo
 * @date 2026-02-19 15:25
 */
class HalfOpenState<R> extends CircuitState<R> {
    protected final AtomicInteger permittedExecutions = new AtomicInteger();

    public HalfOpenState(CircuitBreakerImpl<R> breaker) {
        super(breaker, CircuitStats.create(breaker, capacityFor(breaker), false, null));
        permittedExecutions.set(capacityFor(breaker));
    }

    @Override
    public boolean tryAcquirePermit() {
        return permittedExecutions.getAndUpdate(permits -> permits == 0 ? 0 : permits - 1) > 0;
    }

    @Override
    public void releasePermit() {
        permittedExecutions.incrementAndGet();
    }

    @Override
    public CircuitBreaker.State getState() {
        return CircuitBreaker.State.HALF_OPEN;
    }

    @Override
    public synchronized void handleConfigChange() {
        stats = CircuitStats.create(breaker, capacityFor(breaker), false, stats);
    }

    @Override
    synchronized void checkThreshold(ExecutionContext<R> context) {
        boolean successesExceeded;
        boolean failuresExceeded;

        int successThreshold = config.getSuccessThreshold();
        if (successThreshold != 0) {
            int successThresholdingCapacity = config.getSuccessThresholdingCapacity();
            successesExceeded = stats.getSuccessCount() >= successThreshold;
            failuresExceeded = stats.getFailureCount() > successThresholdingCapacity - successThreshold;
        } else {
            // Failure rate threshold can only be set for time based thresholding
            int failureRateThreshold = config.getFailureRateThreshold();
            if (failureRateThreshold != 0) {
                // Execution threshold can only be set for time based thresholding
                boolean executionThresholdExceeded = stats.getExecutionCount() >= config.getFailureExecutionThreshold();
                failuresExceeded = executionThresholdExceeded && stats.getFailureRate() >= failureRateThreshold;
                successesExceeded = executionThresholdExceeded && stats.getSuccessRate() > 100 - failureRateThreshold;
            } else {
                int failureThresholdingCapacity = config.getFailureThresholdingCapacity();
                int failureThreshold = config.getFailureThreshold();
                failuresExceeded = stats.getFailureCount() >= failureThreshold;
                successesExceeded = stats.getSuccessCount() > failureThresholdingCapacity - failureThreshold;
            }
        }

        if(successesExceeded)
            breaker.close();
        else if(failuresExceeded)
            breaker.open(context);
    }

    private static int capacityFor(CircuitBreaker<?> breaker) {
        int capacity = breaker.getConfig().getSuccessThresholdingCapacity();
        if(capacity == 0)
            capacity = breaker.getConfig().getFailureExecutionThreshold();
        if(capacity == 0)
            capacity = breaker.getConfig().getFailureThresholdingCapacity();
        return capacity;
    }
}
