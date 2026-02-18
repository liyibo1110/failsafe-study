package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.ContextualSupplier;

import java.time.Duration;

/**
 * 可以在2个execution之间delay的policy的配置项
 * @author liyibo
 * @date 2026-02-18 11:32
 */
public abstract class DelayablePolicyConfig<R> extends FailurePolicyConfig<R> {
    Duration delay;
    R delayResult;
    Class<? extends Throwable> delayException;
    ContextualSupplier<R, Duration> delayFn;

    protected DelayablePolicyConfig() {}

    protected DelayablePolicyConfig(DelayablePolicyConfig<R> config) {
        super(config);
        delay = config.delay;
        delayResult = config.delayResult;
        delayException = config.delayException;
        delayFn = config.delayFn;
    }

    public Duration getDelay() {
        return delay;
    }

    public ContextualSupplier<R, Duration> getDelayFn() {
        return delayFn;
    }

    public Class<? extends Throwable> getDelayException() {
        return delayException;
    }

    public R getDelayResult() {
        return delayResult;
    }
}
