package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionAttemptedEvent;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;
import com.github.liyibo1110.failsafe.event.ExecutionScheduledEvent;
import com.github.liyibo1110.failsafe.function.CheckedBiPredicate;
import com.github.liyibo1110.failsafe.function.CheckedPredicate;
import com.github.liyibo1110.failsafe.internal.RetryPolicyImpl;
import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.internal.util.Durations;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author liyibo
 * @date 2026-02-18 13:32
 */
public class RetryPolicyBuilder<R> extends DelayablePolicyBuilder<RetryPolicyBuilder<R>, RetryPolicyConfig<R>, R>
    implements PolicyListeners<RetryPolicyBuilder<R>, R> {

    /** 默认最大重试次数（不算首次） */
    private static final int DEFAULT_MAX_RETRIES = 2;

    RetryPolicyBuilder() {
        super(new RetryPolicyConfig<>());
        config.delay = Duration.ZERO;
        config.maxRetries = DEFAULT_MAX_RETRIES;
        config.abortConditions = new ArrayList<>();
    }

    RetryPolicyBuilder(RetryPolicyConfig<R> config) {
        super(new RetryPolicyConfig<>(config));
    }

    public RetryPolicy<R> build() {
        return new RetryPolicyImpl<>(new RetryPolicyConfig<>(config));
    }

    /**
     * 如果completionPredicate与完成结果匹配，则应中止retry
     */
    public RetryPolicyBuilder<R> abortIf(CheckedBiPredicate<R, ? extends Throwable> completionPredicate) {
        Assert.notNull(completionPredicate, "completionPredicate");
        config.abortConditions.add((CheckedBiPredicate<R, Throwable>) completionPredicate);
        return this;
    }

    public RetryPolicyBuilder<R> abortIf(CheckedPredicate<R> resultPredicate) {
        Assert.notNull(resultPredicate, "resultPredicate");
        config.abortConditions.add(resultPredicateFor(resultPredicate));
        return this;
    }

    public RetryPolicyBuilder<R> abortOn(Class<? extends Throwable> exception) {
        Assert.notNull(exception, "exception");
        return abortOn(Arrays.asList(exception));
    }

    public final RetryPolicyBuilder<R> abortOn(Class<? extends Throwable>... exceptions) {
        Assert.notNull(exceptions, "exceptions");
        Assert.isTrue(exceptions.length > 0, "exceptions cannot be empty");
        return abortOn(Arrays.asList(exceptions));
    }

    /**
     * 指定何时应中止retry
     */
    public RetryPolicyBuilder<R> abortOn(List<Class<? extends Throwable>> exceptions) {
        Assert.notNull(exceptions, "exceptions");
        Assert.isTrue(!exceptions.isEmpty(), "exceptions cannot be empty");
        config.abortConditions.add(failurePredicateFor(exceptions));
        return this;
    }

    public RetryPolicyBuilder<R> abortOn(CheckedPredicate<? extends Throwable> abortPredicate) {
        Assert.notNull(abortPredicate, "abortPredicate");
        config.abortConditions.add(failurePredicateFor(abortPredicate));
        return this;
    }

    public RetryPolicyBuilder<R> abortWhen(R result) {
        config.abortConditions.add(resultPredicateFor(result));
        return this;
    }

    /**
     * 设置abortListener
     */
    public RetryPolicyBuilder<R> onAbort(EventListener<ExecutionCompletedEvent<R>> listener) {
        config.abortListener = Assert.notNull(listener, "listener");
        return this;
    }

    /**
     * 设置failedAttemptListener
     */
    public RetryPolicyBuilder<R> onFailedAttempt(EventListener<ExecutionAttemptedEvent<R>> listener) {
        config.failedAttemptListener = Assert.notNull(listener, "listener");
        return this;
    }

    /**
     * 设置retriesExceededListener
     */
    public RetryPolicyBuilder<R> onRetriesExceeded(EventListener<ExecutionCompletedEvent<R>> listener) {
        config.retriesExceededListener = Assert.notNull(listener, "listener");
        return this;
    }

    /**
     * 设置retryListener
     */
    public RetryPolicyBuilder<R> onRetry(EventListener<ExecutionAttemptedEvent<R>> listener) {
        config.retryListener = Assert.notNull(listener, "listener");
        return this;
    }

    /**
     * 设置retryScheduledListener
     */
    public RetryPolicyBuilder<R> onRetryScheduled(EventListener<ExecutionScheduledEvent<R>> listener) {
        config.retryScheduledListener = Assert.notNull(listener, "listener");
        return this;
    }

    public RetryPolicyBuilder<R> withBackoff(Duration delay, Duration maxDelay) {
        return withBackoff(delay, maxDelay, 2);
    }

    public RetryPolicyBuilder<R> withBackoff(long delay, long maxDelay, ChronoUnit chronoUnit) {
        return withBackoff(delay, maxDelay, chronoUnit, 2);
    }

    public RetryPolicyBuilder<R> withBackoff(long delay, long maxDelay, ChronoUnit chronoUnit, double delayFactor) {
        return withBackoff(Duration.of(delay, chronoUnit), Duration.of(maxDelay, chronoUnit), delayFactor);
    }

    public RetryPolicyBuilder<R> withBackoff(Duration delay, Duration maxDelay, double delayFactor) {
        Assert.notNull(delay, "delay");
        Assert.notNull(maxDelay, "maxDelay");
        delay = Durations.ofSafeNanos(delay);
        maxDelay = Durations.ofSafeNanos(maxDelay);
        Assert.isTrue(!delay.isNegative() && !delay.isZero(), "The delay must be > 0");
        Assert.state(config.maxDuration == null || delay.toNanos() < config.maxDuration.toNanos(), "delay must be < the maxDuration");
        Assert.state(config.jitter == null || delay.toNanos() >= config.jitter.toNanos(), "delay must be >= the jitter duration");
        Assert.isTrue(delay.toNanos() < maxDelay.toNanos(), "delay must be < the maxDelay");
        Assert.isTrue(delayFactor > 1, "delayFactor must be > 1");
        config.delay = delay;
        config.maxDelay = maxDelay;
        config.delayFactor = delayFactor;

        // 上面给了具体的delay，所以这里取消了随机delay
        config.delayMin = null;
        config.delayMax = null;
        return this;
    }

    @Override
    public RetryPolicyBuilder<R> withDelay(Duration delay) {
        Assert.notNull(delay, "delay");
        delay = Durations.ofSafeNanos(delay);
        Assert.state(config.maxDuration == null || delay.toNanos() < config.maxDuration.toNanos(), "delay must be < the maxDuration");
        Assert.state(config.jitter == null || delay.toNanos() >= config.jitter.toNanos(), "delay must be >= the jitter duration");
        super.withDelay(delay);

        // 上面给了具体的delay，所以这里取消了backoff参数和随机delay
        config.maxDelay = null;
        config.delayMin = null;
        config.delayMax = null;
        return this;
    }

    public RetryPolicyBuilder<R> withDelay(long delayMin, long delayMax, ChronoUnit chronoUnit) {
        return withDelay(Duration.of(delayMin, chronoUnit), Duration.of(delayMax, chronoUnit));
    }

    public RetryPolicyBuilder<R> withDelay(Duration delayMin, Duration delayMax) {
        Assert.notNull(delayMin, "delayMin");
        Assert.notNull(delayMax, "delayMax");
        delayMin = Durations.ofSafeNanos(delayMin);
        delayMax = Durations.ofSafeNanos(delayMax);
        Assert.isTrue(!delayMin.isNegative() && !delayMin.isZero(), "delayMin must be > 0");
        Assert.isTrue(!delayMax.isNegative() && !delayMax.isZero(), "delayMax must be > 0");
        Assert.isTrue(delayMin.toNanos() < delayMax.toNanos(), "delayMin must be < delayMax");
        Assert.state(config.maxDuration == null || delayMax.toNanos() < config.maxDuration.toNanos(), "delayMax must be < the maxDuration");
        Assert.state(config.jitter == null || delayMin.toNanos() >= config.jitter.toNanos(), "delayMin must be >= the jitter duration");
        config.delayMin = delayMin;
        config.delayMax = delayMax;

        config.delay = Duration.ZERO;
        config.maxDelay = null;
        return this;
    }

    public RetryPolicyBuilder<R> withJitter(double jitterFactor) {
        Assert.isTrue(jitterFactor >= 0.0 && jitterFactor <= 1.0, "jitterFactor must be >= 0 and <= 1");
        config.jitterFactor = jitterFactor;

        config.jitter = null;
        return this;
    }

    public RetryPolicyBuilder<R> withJitter(Duration jitter) {
        Assert.notNull(jitter, "jitter");
        jitter = Durations.ofSafeNanos(jitter);
        Assert.isTrue(jitter.toNanos() > 0, "jitter must be > 0");
        boolean validJitter = config.delayMin != null
                ? jitter.toNanos() <= config.delayMin.toNanos()
                : config.delay == Duration.ZERO || jitter.toNanos() < config.delay.toNanos();
        Assert.state(validJitter, "jitter must be < the minimum configured delay");
        config.jitter = jitter;

        config.jitterFactor = 0;
        return this;
    }

    public RetryPolicyBuilder<R> withMaxAttempts(int maxAttempts) {
        Assert.isTrue(maxAttempts != 0, "maxAttempts cannot be 0");
        Assert.isTrue(maxAttempts >= -1, "maxAttempts must be >= -1");
        config.maxRetries = maxAttempts == -1 ? -1 : maxAttempts - 1;
        return this;
    }

    public RetryPolicyBuilder<R> withMaxDuration(Duration maxDuration) {
        Assert.notNull(maxDuration, "maxDuration");
        maxDuration = Durations.ofSafeNanos(maxDuration);
        Assert.state(maxDuration.toNanos() > config.delay.toNanos(), "maxDuration must be > the delay");
        Assert.state(config.delayMax == null || maxDuration.toNanos() > config.delayMax.toNanos(), "maxDuration must be > the max random delay");
        config.maxDuration = maxDuration;
        return this;
    }

    public RetryPolicyBuilder<R> withMaxRetries(int maxRetries) {
        Assert.isTrue(maxRetries >= -1, "maxRetries must be >= to -1");
        config.maxRetries = maxRetries;
        return this;
    }
}
