package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.ContextualSupplier;
import com.github.liyibo1110.failsafe.internal.util.Assert;

import java.time.Duration;

/**
 * @author liyibo
 * @date 2026-02-18 13:32
 */
public class DelayablePolicyBuilder<S, C extends DelayablePolicyConfig<R>, R> extends FailurePolicyBuilder<S, C, R> {
    protected DelayablePolicyBuilder(C config) {
        super(config);
    }

    public S withDelay(Duration delay) {
        Assert.notNull(delay, "delay");
        Assert.isTrue(delay.toNanos() > 0, "delay must be greater than 0");
        config.delay = delay;
        return (S)this;
    }

    public S withDelayFn(ContextualSupplier<R, Duration> delayFunction) {
        Assert.notNull(delayFunction, "delayFunction");
        config.delayFn = delayFunction;
        return (S)this;
    }

    public <F extends Throwable> S withDelayFnOn(ContextualSupplier<R, Duration> delayFunction, Class<F> exception) {
        withDelayFn(delayFunction);
        Assert.notNull(exception, "exception");
        config.delayException = exception;
        return (S)this;
    }

    public S withDelayFnWhen(ContextualSupplier<R, Duration> delayFunction, R result) {
        withDelayFn(delayFunction);
        Assert.notNull(result, "result");
        config.delayResult = result;
        return (S)this;
    }
}
