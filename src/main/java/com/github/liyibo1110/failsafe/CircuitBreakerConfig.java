package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.CircuitBreakerStateChangedEvent;
import com.github.liyibo1110.failsafe.event.EventListener;

import java.time.Duration;

/**
 * @author liyibo
 * @date 2026-02-19 14:50
 */
public class CircuitBreakerConfig<R> extends DelayablePolicyConfig<R> {
    // failure相关配置
    int failureThreshold;
    int failureRateThreshold;
    int failureThresholdingCapacity;
    int failureExecutionThreshold;
    Duration failureThresholdingPeriod;

    // success相关配置
    int successThreshold;
    int successThresholdingCapacity;

    EventListener<CircuitBreakerStateChangedEvent> openListener;
    EventListener<CircuitBreakerStateChangedEvent> halfOpenListener;
    EventListener<CircuitBreakerStateChangedEvent> closeListener;

    CircuitBreakerConfig() {}

    CircuitBreakerConfig(CircuitBreakerConfig<R> config) {
        super(config);
        failureThreshold = config.failureThreshold;
        failureRateThreshold = config.failureRateThreshold;
        failureThresholdingCapacity = config.failureThresholdingCapacity;
        failureExecutionThreshold = config.failureExecutionThreshold;
        failureThresholdingPeriod = config.failureThresholdingPeriod;
        successThreshold = config.successThreshold;
        successThresholdingCapacity = config.successThresholdingCapacity;
        openListener = config.openListener;
        halfOpenListener = config.halfOpenListener;
        closeListener = config.closeListener;
    }

    public Duration getDelay() {
        return delay;
    }

    public int getFailureThreshold() {
        return failureThreshold;
    }

    public int getFailureThresholdingCapacity() {
        return failureThresholdingCapacity;
    }

    public int getFailureRateThreshold() {
        return failureRateThreshold;
    }

    public Duration getFailureThresholdingPeriod() {
        return failureThresholdingPeriod;
    }

    public int getFailureExecutionThreshold() {
        return failureExecutionThreshold;
    }

    public int getSuccessThreshold() {
        return successThreshold;
    }

    public int getSuccessThresholdingCapacity() {
        return successThresholdingCapacity;
    }

    public EventListener<CircuitBreakerStateChangedEvent> getOpenListener() {
        return openListener;
    }

    public EventListener<CircuitBreakerStateChangedEvent> getHalfOpenListener() {
        return halfOpenListener;
    }

    public EventListener<CircuitBreakerStateChangedEvent> getCloseListener() {
        return closeListener;
    }
}
