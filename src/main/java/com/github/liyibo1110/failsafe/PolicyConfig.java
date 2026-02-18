package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;

/**
 * policy的配置相关（只有2个listener可配置）
 * @author liyibo
 * @date 2026-02-17 18:49
 */
public abstract class PolicyConfig<R> {
    volatile EventListener<ExecutionCompletedEvent<R>> successListener;
    volatile EventListener<ExecutionCompletedEvent<R>> failureListener;

    protected PolicyConfig() {}

    protected PolicyConfig(PolicyConfig<R> config) {
        successListener = config.successListener;
        failureListener = config.failureListener;
    }

    public EventListener<ExecutionCompletedEvent<R>> getSuccessListener() {
        return successListener;
    }

    public EventListener<ExecutionCompletedEvent<R>> getFailureListener() {
        return failureListener;
    }
}
