package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;
import com.github.liyibo1110.failsafe.function.AsyncRunnable;
import com.github.liyibo1110.failsafe.function.CheckedRunnable;
import com.github.liyibo1110.failsafe.function.CheckedSupplier;
import com.github.liyibo1110.failsafe.function.ContextualRunnable;
import com.github.liyibo1110.failsafe.function.ContextualSupplier;
import com.github.liyibo1110.failsafe.internal.EventHandler;
import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.spi.AsyncExecutionInternal;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.FailsafeFuture;
import com.github.liyibo1110.failsafe.spi.Scheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.BiConsumer;
import java.util.function.Function;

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
     * 运行给定的CheckedSupplier，附带policy
     */
    public <T extends R> T get(CheckedSupplier<T> supplier) {
        return call(Functions.toCtxSupplier(supplier));
    }

    public <T extends R> T get(ContextualSupplier<T, T> supplier) {
        return call(Assert.notNull(supplier, "supplier"));
    }

    /**
     * 返回一个Call对象，可以用来执行runnable，直接返回成功结果或超过配置的policy为止
     */
    public Call<Void> newCall(ContextualRunnable<Void> runnable) {
        return callSync(Functions.toCtxSupplier(runnable));
    }

    public <T extends R> Call<T> newCall(ContextualSupplier<T, T> supplier) {
        return callSync(Assert.notNull(supplier, "supplier"));
    }

    /**
     * 异步执行supplier，直到返回成功结果或超出配置的policy
     */
    public <T extends R> CompletableFuture<T> getAsync(CheckedSupplier<T> supplier) {
        return callAsync(future -> Functions.getPromise(Functions.toCtxSupplier(supplier), executor), false);
    }

    public <T extends R> CompletableFuture<T> getAsync(ContextualSupplier<T, T> supplier) {
        return callAsync(future -> Functions.getPromise(supplier, executor), false);
    }

    /**
     * 该方法用于于异步代码集成。
     * 异步执行runnable，直到记录到成功结果或超出policy配置策略，执行必须通过AsyncExecution.record方法之一来进行记录，
     * 如果需要，该方法将根据配置的策略触发失败处理，否则生成的CompletableFuture将完成。
     * runnable抛出的任何异常都将通过AsyncExecution.recordException(Throwable)自动记录
     */
    public <T extends R> CompletableFuture<T> getAsyncExecution(AsyncRunnable<T> runnable) {
        return callAsync(future -> Functions.getPromiseExecution(runnable, executor), true);
    }

    /**
     * 异步执行supplier，直到结果future成功完成或超出policy。
     * 如果提供的CompletionStage是个Future，则取消由此产生的CompletableFuture将自动取消该CompletionStage
     */
    public <T extends R> CompletableFuture<T> getStageAsync(CheckedSupplier<? extends CompletionStage<T>> supplier) {
        return callAsync(future -> Functions.getPromiseOfStage(Functions.toCtxSupplier(supplier), future, executor), false);
    }

    public <T extends R> CompletableFuture<T> getStageAsync(ContextualSupplier<T, ? extends CompletionStage<T>> supplier) {
        return callAsync(future -> Functions.getPromiseOfStage(supplier, future, executor), false);
    }

    public void run(CheckedRunnable runnable) {
        call(Functions.toCtxSupplier(runnable));
    }

    public void run(ContextualRunnable<Void> runnable) {
        call(Functions.toCtxSupplier(runnable));
    }

    public CompletableFuture<Void> runAsync(CheckedRunnable runnable) {
        return callAsync(future -> Functions.getPromise(Functions.toCtxSupplier(runnable), executor), false);
    }

    public CompletableFuture<Void> runAsync(ContextualRunnable<Void> runnable) {
        return callAsync(future -> Functions.getPromise(Functions.toCtxSupplier(runnable), executor), false);
    }

    public CompletableFuture<Void> runAsyncExecution(AsyncRunnable<Void> runnable) {
        return callAsync(future -> Functions.getPromiseExecution(runnable, executor), true);
    }

    /**
     * 注册一个ExecutionCompletedEvent的监听器，当调用根据所有policy都成功完成，或所有policy都exceeded，会通知该监听器
     * 注意监听器内部抛出的任何异常会被忽略
     */
    public FailsafeExecutor<R> onComplete(EventListener<ExecutionCompletedEvent<R>> listener) {
        completeHandler = EventHandler.ofExecutionCompleted(Assert.notNull(listener, "listener"));
        return this;
    }

    /**
     * 注册一个ExecutionCompletedEvent的监听器，当任务执行失败时调用。
     * 注意监听器内部抛出的任何异常会被忽略，若要为执行失败提供替代结果，需要使用Fallback。
     */
    public FailsafeExecutor<R> onFailure(EventListener<ExecutionCompletedEvent<R>> listener) {
        failureHandler = EventHandler.ofExecutionCompleted(Assert.notNull(listener, "listener"));
        return this;
    }

    /**
     * 注册一个ExecutionCompletedEvent的监听器，当任务执行成功时调用。
     * 如果配置了多个policy，则会在执行完成且所有policy都成功时调用，如果所有policy都未成功，则改为调用onFailure的监听器
     */
    public FailsafeExecutor<R> onSuccess(EventListener<ExecutionCompletedEvent<R>> listener) {
        successHandler = EventHandler.ofExecutionCompleted(Assert.notNull(listener, "listener"));
        return this;
    }

    /**
     * 修改scheduler
     */
    public FailsafeExecutor<R> with(ScheduledExecutorService scheduledExecutorService) {
        this.scheduler = Scheduler.of(Assert.notNull(scheduledExecutorService, "scheduledExecutorService"));
        return this;
    }

    public FailsafeExecutor<R> with(ExecutorService executorService) {
        this.scheduler = Scheduler.of(Assert.notNull(executorService, "executorService"));
        return this;
    }

    /**
     * 修改executor
     */
    public FailsafeExecutor<R> with(Executor executor) {
        Assert.notNull(executor, "executor");
        if(executor instanceof ExecutorService)
            this.with((ExecutorService)executor);
        else
            this.executor = executor;
        return this;
    }

    public FailsafeExecutor<R> with(Scheduler scheduler) {
        this.scheduler = Assert.notNull(scheduler, "scheduler");
        return this;
    }

    /**
     * 同步调用一个ContextualSupplier
     */
    private <T> T call(ContextualSupplier<T, T> innerSupplier) {
        SyncExecutionImpl<T> execution = new SyncExecutionImpl(this, scheduler, null, Functions.get(innerSupplier, executor));
        return execution.executeSync();
    }

    /**
     * 生成Call对象，该Call会以同步方式调用innerSupplier，并根据配置的policy处理结果
     */
    private <T> Call<T> callSync(ContextualSupplier<T, T> innerSupplier) {
        CallImpl<T> call = new CallImpl<>();
        new SyncExecutionImpl(this, scheduler, call, Functions.get(innerSupplier, executor));
        return call;
    }

    /**
     * 通过配置的scheduler调用异步的innerFn，并根据配置的policy处理结果
     */
    private <T> CompletableFuture<T> callAsync(
            Function<FailsafeFuture<T>, Function<AsyncExecutionInternal<T>, CompletableFuture<ExecutionResult<T>>>> innerFn,
            boolean asyncExecution) {
        FailsafeFuture<T> future = new FailsafeFuture(completionHandler);
        AsyncExecutionImpl<T> execution = new AsyncExecutionImpl(policies, scheduler, future, asyncExecution, innerFn.apply(future));
        future.setExecution(execution);
        execution.executeAsync();
        return future;
    }

    /** EventHandler::handle方法，注意这是个字段定义，不是方法定义 */
    final BiConsumer<ExecutionResult<R>, ExecutionContext<R>> completionHandler = (result, context) -> {
        if(successHandler != null && result.getSuccessAll())
            successHandler.handle(result, context);
        else if(failureHandler != null && !result.getSuccessAll())
            failureHandler.handle(result, context);

        if(completeHandler != null)
            completeHandler.handle(result, context);
    };
}
