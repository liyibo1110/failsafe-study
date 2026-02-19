package com.github.liyibo1110.failsafe;

import java.time.Duration;

/**
 * 断路器
 * @author liyibo
 * @date 2026-02-16 12:20
 */
public interface CircuitBreaker<R> extends Policy<R> {
    static <R> CircuitBreakerBuilder<R> builder() {
        return new CircuitBreakerBuilder<>();
    }

    static <R> CircuitBreakerBuilder<R> builder(CircuitBreakerConfig<R> config) {
        return new CircuitBreakerBuilder<>(config);
    }

    static <R> CircuitBreaker<R> ofDefaults() {
        return CircuitBreaker.<R>builder().build();
    }

    /**
     * 断路器状态，只有基础的3种，比resilience4j要少很多
     */
    enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    @Override
    CircuitBreakerConfig<R> getConfig();

    default void acquirePermit() {
        if(!tryAcquirePermit())
            throw new CircuitBreakerOpenException(this);
    }

    boolean tryAcquirePermit();

    /**
     * 断路器状态设置为open
     */
    void open();

    /**
     * 断路器状态设置为close
     */
    void close();

    /**
     * 断路器状态设置为halfOpen
     */
    void halfOpen();

    State getState();

    int getExecutionCount();

    Duration getRemainingDelay();

    long getFailureCount();

    int getFailureRate();

    int getSuccessCount();

    int getSuccessRate();

    boolean isOpen();

    boolean isClosed();

    boolean isHalfOpen();

    void recordFailure();

    void recordException(Throwable exception);

    void recordResult(R result);

    void recordSuccess();
}
