package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.ContextualSupplier;
import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.spi.Scheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * 根据配置的策略来处理故障的执行器，通过Failsafe.with(policy)或Failsafe.none()来创建
 * 默认情况下，异步执行是在ForkJoinPool的commonPool上运行，可以通过with(ScheduledExecutorService)配置其它执行器。
 * 所有异步执行都可以通过返回的CompletableFuture进行取消和中断，即使是ForkJoinPool或CompletionStage运行的执行也一样。
 * @author liyibo
 * @date 2026-02-16 01:21
 */
public class FailsafeExecutor<R> {
    /** 异步执行器 */
    private Scheduler scheduler = Scheduler.DEFAULT;
    private Executor executor;

    final List<? extends Policy<R>> policies;

    private volatile EventHandler<R> completeHandler;
    private volatile EventHandler<R> failureHandler;
    private volatile EventHandler<R> successHandler;

    FailsafeExecutor(List<? extends Policy<R>> policies) {
        this.policies = policies;
    }

    public List<? extends Policy<R>> getPolicies() {
        return policies;
    }

    /**
     * 追加一个Policy，同时返回新的FailsafeExecutor实例
     */
    public <P extends Policy<R>> FailsafeExecutor<R> compose(P innerPolicy) {
        Assert.notNull(innerPolicy, "innerPolicy");
        List<Policy<R>> composed = new ArrayList<>(policies);
        composed.add(innerPolicy);
        return new FailsafeExecutor<>(composed);
    }

    /**
     * 同步调用一个ContextualSupplier
     */
    private <T> T call(ContextualSupplier<T, T> innerSupplier) {
        SyncExecutionImpl<T> execution = new SyncExecutionImpl(this, scheduler, null, Functions.get(innerSupplier, executor));
        return execution.executeSync();
    }
}
