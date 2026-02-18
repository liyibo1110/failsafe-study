package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;
import com.github.liyibo1110.failsafe.internal.util.Assert;

/**
 * 名字有点令人误解，其实是用来创建PolicyConfig实例的（Builder -> Config -> Policy），并不是Policy。
 * 其子类才会有build方法，同时它还是个PolicyListeners。
 * @author liyibo
 * @date 2026-02-18 11:15
 */
public abstract class PolicyBuilder<S, C extends PolicyConfig<R>, R> implements PolicyListeners<S, R> {
    protected C config;

    protected PolicyBuilder(C config) {
        this.config = config;
    }

    @Override
    public S onSuccess(EventListener<ExecutionCompletedEvent<R>> listener) {
        config.successListener = Assert.notNull(listener, "listener");
        return (S)this;
    }

    @Override
    public S onFailure(EventListener<ExecutionCompletedEvent<R>> listener) {
        config.failureListener = Assert.notNull(listener, "listener");
        return (S) this;
    }
}
