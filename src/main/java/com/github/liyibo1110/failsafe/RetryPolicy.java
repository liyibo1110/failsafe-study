package com.github.liyibo1110.failsafe;

/**
 * retry功能的policy
 * @author liyibo
 * @date 2026-02-18 13:24
 */
public interface RetryPolicy<R> extends Policy<R> {

    static <R> RetryPolicyBuilder<R> builder() {
        return new RetryPolicyBuilder<>();
    }

    static <R> RetryPolicyBuilder<R> builder(RetryPolicyConfig<R> config) {
        return new RetryPolicyBuilder<>(config);
    }

    static <R> RetryPolicy<R> ofDefaults() {
        return RetryPolicy.<R>builder().build();
    }

    @Override
    RetryPolicyConfig<R> getConfig();
}
