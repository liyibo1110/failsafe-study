package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionAttemptedEvent;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;
import com.github.liyibo1110.failsafe.event.ExecutionScheduledEvent;
import com.github.liyibo1110.failsafe.function.CheckedBiPredicate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * retry policy的配置项
 * @author liyibo
 * @date 2026-02-18 13:25
 */
public class RetryPolicyConfig<R> extends DelayablePolicyConfig<R> {
    Duration delayMin;
    Duration delayMax;
    double delayFactor;
    Duration maxDelay;
    Duration jitter;
    double jitterFactor;
    Duration maxDuration;
    int maxRetries;
    List<CheckedBiPredicate<R, Throwable>> abortConditions;

    EventListener<ExecutionCompletedEvent<R>> abortListener;
    EventListener<ExecutionAttemptedEvent<R>> failedAttemptListener;
    EventListener<ExecutionCompletedEvent<R>> retriesExceededListener;
    EventListener<ExecutionAttemptedEvent<R>> retryListener;
    EventListener<ExecutionScheduledEvent<R>> retryScheduledListener;

    RetryPolicyConfig() {}

    RetryPolicyConfig(RetryPolicyConfig<R> config) {
        super(config);
        delayMin = config.delayMin;
        delayMax = config.delayMax;
        delayFactor = config.delayFactor;
        maxDelay = config.maxDelay;
        jitter = config.jitter;
        jitterFactor = config.jitterFactor;
        maxDuration = config.maxDuration;
        maxRetries = config.maxRetries;
        abortConditions = new ArrayList<>(config.abortConditions);
        abortListener = config.abortListener;
        failedAttemptListener = config.failedAttemptListener;
        retriesExceededListener = config.retriesExceededListener;
        retryListener = config.retryListener;
        retryScheduledListener = config.retryScheduledListener;
    }

    /**
     * 根据配置的最大retry次数（maxRetries）和最大持续时间（maxDuration），返回policy是否允许重试
     */
    public boolean allowsRetries() {
        int maxRetries = getMaxRetries();
        Duration maxDuration = getMaxDuration();
        return (maxRetries == -1 || maxRetries > 0) && (maxDuration == null || maxDuration.toNanos() > 0);
    }

    public List<CheckedBiPredicate<R, Throwable>> getAbortConditions() {
        return abortConditions;
    }

    public Duration getDelay() {
        return super.getDelay();
    }

    public Duration getDelayMin() {
        return delayMin;
    }

    public Duration getDelayMax() {
        return delayMax;
    }

    public double getDelayFactor() {
        return delayFactor;
    }

    public Duration getJitter() {
        return jitter;
    }

    public double getJitterFactor() {
        return jitterFactor;
    }

    public int getMaxAttempts() {
        return maxRetries == -1 ? -1 : maxRetries + 1;
    }

    public Duration getMaxDelay() {
        return maxDelay;
    }

    public Duration getMaxDuration() {
        return maxDuration;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public EventListener<ExecutionCompletedEvent<R>> getAbortListener() {
        return abortListener;
    }

    public EventListener<ExecutionAttemptedEvent<R>> getFailedAttemptListener() {
        return failedAttemptListener;
    }

    public EventListener<ExecutionCompletedEvent<R>> getRetriesExceededListener() {
        return retriesExceededListener;
    }

    public EventListener<ExecutionAttemptedEvent<R>> getRetryListener() {
        return retryListener;
    }

    public EventListener<ExecutionScheduledEvent<R>> getRetryScheduledListener() {
        return retryScheduledListener;
    }
}
