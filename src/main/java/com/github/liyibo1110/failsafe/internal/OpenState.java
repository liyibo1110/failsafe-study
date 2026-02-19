package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreaker;

import java.time.Duration;

/**
 * @author liyibo
 * @date 2026-02-19 15:24
 */
class OpenState<R> extends CircuitState<R> {
    private final long startTime = System.nanoTime();
    private final long delayNanos;

    public OpenState(CircuitBreakerImpl<R> breaker, CircuitState<R> previousState, Duration delay) {
        super(breaker, previousState.stats);
        this.delayNanos = delay.toNanos();
    }

    @Override
    public boolean tryAcquirePermit() {
        if(System.nanoTime() - startTime >= delayNanos) {
            breaker.halfOpen();
            return breaker.tryAcquirePermit();
        }
        return false;
    }

    @Override
    public Duration getRemainingDelay() {
        long elapsedTime = System.nanoTime() - startTime;
        long remainingDelay = delayNanos - elapsedTime;
        return Duration.ofNanos(Math.max(remainingDelay, 0));
    }

    @Override
    public CircuitBreaker.State getState() {
        return CircuitBreaker.State.OPEN;
    }
}
