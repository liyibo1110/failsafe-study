package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.CircuitBreakerStateChangedEvent;
import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.internal.CircuitBreakerImpl;
import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.internal.util.Durations;

import java.time.Duration;

/**
 * @author liyibo
 * @date 2026-02-19 14:53
 */
public class CircuitBreakerBuilder<R> extends DelayablePolicyBuilder<CircuitBreakerBuilder<R>, CircuitBreakerConfig<R>, R>
    implements PolicyListeners<CircuitBreakerBuilder<R>, R> {

    CircuitBreakerBuilder() {
        super(new CircuitBreakerConfig<>());
        config.delay = Duration.ofMinutes(1);
        config.failureThreshold = 1;
        config.failureThresholdingCapacity = 1;
    }

    CircuitBreakerBuilder(CircuitBreakerConfig<R> config) {
        super(new CircuitBreakerConfig<>(config));
    }

    public CircuitBreaker<R> build() {
        return new CircuitBreakerImpl<>(new CircuitBreakerConfig<>(config));
    }

    public CircuitBreakerBuilder<R> onOpen(EventListener<CircuitBreakerStateChangedEvent> listener) {
        config.openListener = Assert.notNull(listener, "listener");
        return this;
    }

    public CircuitBreakerBuilder<R> onClose(EventListener<CircuitBreakerStateChangedEvent> listener) {
        config.closeListener = Assert.notNull(listener, "runnable");
        return this;
    }

    public CircuitBreakerBuilder<R> onHalfOpen(EventListener<CircuitBreakerStateChangedEvent> listener) {
        config.halfOpenListener = Assert.notNull(listener, "runnable");
        return this;
    }

    public CircuitBreakerBuilder<R> withDelay(Duration delay) {
        Assert.notNull(delay, "delay");
        delay = Durations.ofSafeNanos(delay);
        Assert.isTrue(delay.toNanos() >= 0, "delay must be >= 0");
        config.delay = delay;
        return this;
    }

    public CircuitBreakerBuilder<R> withFailureThreshold(int failureThreshold) {
        return withFailureThreshold(failureThreshold, failureThreshold);
    }

    public CircuitBreakerBuilder<R> withFailureThreshold(int failureThreshold, int failureThresholdingCapacity) {
        Assert.isTrue(failureThreshold >= 1, "failureThreshold must be >= 1");
        Assert.isTrue(failureThresholdingCapacity >= 1, "failureThresholdingCapacity must be >= 1");
        Assert.isTrue(failureThresholdingCapacity >= failureThreshold, "failureThresholdingCapacity must be >= failureThreshold");
        config.failureThreshold = failureThreshold;
        config.failureThresholdingCapacity = failureThresholdingCapacity;
        return this;
    }

    public CircuitBreakerBuilder<R> withFailureThreshold(int failureThreshold, Duration failureThresholdingPeriod) {
        return withFailureThreshold(failureThreshold, failureThreshold, failureThresholdingPeriod);
    }

    public CircuitBreakerBuilder<R> withFailureThreshold(int failureThreshold, int failureExecutionThreshold,
                                                         Duration failureThresholdingPeriod) {
        Assert.isTrue(failureThreshold >= 1, "failureThreshold must be >= 1");
        Assert.isTrue(failureExecutionThreshold >= failureThreshold, "failureExecutionThreshold must be >= failureThreshold");
        assertFailureExecutionThreshold(failureExecutionThreshold);
        assertFailureThresholdingPeriod(failureThresholdingPeriod);
        config.failureThreshold = failureThreshold;
        config.failureThresholdingCapacity = failureThreshold;
        config.failureExecutionThreshold = failureExecutionThreshold;
        config.failureThresholdingPeriod = failureThresholdingPeriod;
        return this;
    }

    public CircuitBreakerBuilder<R> withFailureRateThreshold(int failureRateThreshold, int failureExecutionThreshold,
                                                             Duration failureThresholdingPeriod) {
        Assert.isTrue(failureRateThreshold >= 1 && failureRateThreshold <= 100, "failureRateThreshold must be between 1 and 100");
        assertFailureExecutionThreshold(failureExecutionThreshold);
        assertFailureThresholdingPeriod(failureThresholdingPeriod);
        config.failureRateThreshold = failureRateThreshold;
        config.failureExecutionThreshold = failureExecutionThreshold;
        config.failureThresholdingPeriod = failureThresholdingPeriod;
        return this;
    }

    private void assertFailureExecutionThreshold(int failureExecutionThreshold) {
        Assert.isTrue(failureExecutionThreshold >= 1, "failureExecutionThreshold must be >= 1");
    }

    private void assertFailureThresholdingPeriod(Duration failureThresholdingPeriod) {
        Assert.notNull(failureThresholdingPeriod, "failureThresholdingPeriod");
        Assert.isTrue(failureThresholdingPeriod.toMillis() >= 10, "failureThresholdingPeriod must be >= 10 ms");
    }

    public CircuitBreakerBuilder<R> withSuccessThreshold(int successThreshold) {
        return withSuccessThreshold(successThreshold, successThreshold);
    }

    public CircuitBreakerBuilder<R> withSuccessThreshold(int successThreshold, int successThresholdingCapacity) {
        Assert.isTrue(successThreshold >= 1, "successThreshold must be >= 1");
        Assert.isTrue(successThresholdingCapacity >= 1, "successThresholdingCapacity must be >= 1");
        Assert.isTrue(successThresholdingCapacity >= successThreshold, "successThresholdingCapacity must be >= successThreshold");
        config.successThreshold = successThreshold;
        config.successThresholdingCapacity = successThresholdingCapacity;
        return this;
    }
}
