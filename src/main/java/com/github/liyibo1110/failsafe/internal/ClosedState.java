package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreaker;
import com.github.liyibo1110.failsafe.ExecutionContext;

/**
 * @author liyibo
 * @date 2026-02-19 15:23
 */
class ClosedState<R> extends CircuitState<R> {
    public ClosedState(CircuitBreakerImpl<R> breaker) {
        super(breaker, CircuitStats.create(breaker, capacityFor(breaker), true, null));
    }

    @Override
    public boolean tryAcquirePermit() {
        return true;
    }

    @Override
    public CircuitBreaker.State getState() {
        return CircuitBreaker.State.CLOSED;
    }

    @Override
    public synchronized void handleConfigChange() {
        stats = CircuitStats.create(breaker, capacityFor(breaker), true, stats);
    }

    @Override
    synchronized void checkThreshold(ExecutionContext<R> context) {
        // Execution threshold can only be set for time based thresholding
        if (stats.getExecutionCount() >= config.getFailureExecutionThreshold()) {
            // Failure rate threshold can only be set for time based thresholding
            double failureRateThreshold = config.getFailureRateThreshold();
            if ((failureRateThreshold != 0 && stats.getFailureRate() >= failureRateThreshold) || (failureRateThreshold == 0
                    && stats.getFailureCount() >= config.getFailureThreshold()))
                breaker.open(context);
        }
    }

    private static int capacityFor(CircuitBreaker<?> breaker) {
        if(breaker.getConfig().getFailureExecutionThreshold() != 0)
            return breaker.getConfig().getFailureExecutionThreshold();
        else
            return breaker.getConfig().getFailureThresholdingCapacity();
    }
}
