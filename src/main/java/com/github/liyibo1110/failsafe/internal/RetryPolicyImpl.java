package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.RetryPolicy;
import com.github.liyibo1110.failsafe.RetryPolicyConfig;
import com.github.liyibo1110.failsafe.function.CheckedBiPredicate;
import com.github.liyibo1110.failsafe.spi.DelayablePolicy;
import com.github.liyibo1110.failsafe.spi.FailurePolicy;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;

/**
 * @author liyibo
 * @date 2026-02-18 23:33
 */
public class RetryPolicyImpl<R> implements RetryPolicy<R>, FailurePolicy<R>, DelayablePolicy<R> {
    private final RetryPolicyConfig<R> config;

    public RetryPolicyImpl(RetryPolicyConfig<R> config) {
        this.config = config;
    }

    @Override
    public RetryPolicyConfig<R> getConfig() {
        return config;
    }

    /**
     * 是否要中止retry
     */
    public boolean isAbortable(R result, Throwable failure) {
        for(CheckedBiPredicate<R, Throwable> predicate : config.getAbortConditions()) {
            try {
                if(predicate.test(result, failure))
                    return true;
            } catch (Throwable ignore) {
                // nothing to do
            }
        }
        return false;
    }

    @Override
    public PolicyExecutor<R> toExecutor(int policyIndex) {
        return new RetryPolicyExecutor<>(this, policyIndex);
    }
}
