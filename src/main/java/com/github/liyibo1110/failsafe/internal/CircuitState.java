package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreaker;
import com.github.liyibo1110.failsafe.CircuitBreakerConfig;
import com.github.liyibo1110.failsafe.ExecutionContext;

import java.time.Duration;

/**
 * 断路器的状态基类
 * @author liyibo
 * @date 2026-02-19 14:59
 */
abstract class CircuitState<R> {
    final CircuitBreakerImpl<R> breaker;
    final CircuitBreakerConfig<R> config;
    volatile CircuitStats stats;

    CircuitState(CircuitBreakerImpl<R> breaker, CircuitStats stats) {
        this.breaker = breaker;
        this.config = breaker.getConfig();
        this.stats = stats;
    }

    public Duration getRemainingDelay() {
        return Duration.ZERO;
    }

    public CircuitStats getStats() {
        return stats;
    }

    public abstract CircuitBreaker.State getState();

    public synchronized void recordFailure(ExecutionContext<R> context) {
        stats.recordFailure();
        checkThreshold(context);
        releasePermit();
    }

    public synchronized void recordSuccess() {
        stats.recordSuccess();
        checkThreshold(null);
        releasePermit();
    }

    public void handleConfigChange() {
    }

    void checkThreshold(ExecutionContext<R> context) {
    }

    abstract boolean tryAcquirePermit();

    void releasePermit() {
    }
}
