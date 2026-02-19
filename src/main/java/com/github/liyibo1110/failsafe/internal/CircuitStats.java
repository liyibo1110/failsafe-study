package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreaker;

import java.time.Clock;

/**
 * 断路器的类型（按照时间、按照次数、默认实现）
 * @author liyibo
 * @date 2026-02-19 15:00
 */
interface CircuitStats {
    static CircuitStats create(CircuitBreaker<?> breaker, int capacity, boolean supportsTimeBased,
                               CircuitStats oldStats) {
        if(supportsTimeBased && breaker.getConfig().getFailureThresholdingPeriod() != null) {
            return new TimedCircuitStats(TimedCircuitStats.DEFAULT_BUCKET_COUNT, breaker.getConfig().getFailureThresholdingPeriod(),
                    new TimedCircuitStats.Clock(), oldStats);
        }else if(capacity > 1) {
            return new CountingCircuitStats(capacity, oldStats);
        }else {
            return new DefaultCircuitStats();
        }
    }

    default void copyExecutions(CircuitStats oldStats) {
        for(int i = 0; i < oldStats.getSuccessCount(); i++)
            this.recordSuccess();
        for(int i = 0; i < oldStats.getFailureCount(); i++)
            recordFailure();
    }

    int getFailureCount();

    int getExecutionCount();

    int getSuccessCount();

    int getFailureRate();

    int getSuccessRate();

    void recordFailure();

    void recordSuccess();

    void reset();
}
