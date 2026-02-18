package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.ExecutionContext;
import com.github.liyibo1110.failsafe.RetryPolicyConfig;
import com.github.liyibo1110.failsafe.internal.util.RandomDelay;
import com.github.liyibo1110.failsafe.spi.AsyncExecutionInternal;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.FailsafeFuture;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;
import com.github.liyibo1110.failsafe.spi.Scheduler;
import com.github.liyibo1110.failsafe.spi.SyncExecutionInternal;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * @author liyibo
 * @date 2026-02-18 23:35
 */
public class RetryPolicyExecutor<R> extends PolicyExecutor<R> {
    private final RetryPolicyImpl<R> retryPolicy;
    private final RetryPolicyConfig<R> config;

    // 可变的state
    private volatile int failedAttempts;
    private volatile boolean retriesExceeded;
    private volatile long lastDelayNanos;

    private final EventHandler<R> abortHandler;
    private final EventHandler<R> failedAttemptHandler;
    private final EventHandler<R> retriesExceededHandler;
    private final EventHandler<R> retryHandler;
    private final EventHandler<R> retryScheduledHandler;

    public RetryPolicyExecutor(RetryPolicyImpl<R> retryPolicy, int policyIndex) {
        super(retryPolicy, policyIndex);
        this.retryPolicy = retryPolicy;
        this.config = retryPolicy.getConfig();
        this.abortHandler = EventHandler.ofExecutionCompleted(config.getAbortListener());
        this.failedAttemptHandler = EventHandler.ofExecutionAttempted(config.getFailedAttemptListener());
        this.retriesExceededHandler = EventHandler.ofExecutionCompleted(config.getRetriesExceededListener());
        this.retryHandler = EventHandler.ofExecutionAttempted(config.getRetryListener());
        this.retryScheduledHandler = EventHandler.ofExecutionScheduled(config.getRetryScheduledListener());
    }

    /**
     * 对给定的innerFn进行装饰，增加retry功能（同步）
     */
    @Override
    public Function<SyncExecutionInternal<R>, ExecutionResult<R>> apply(
            Function<SyncExecutionInternal<R>, ExecutionResult<R>> innerFn, Scheduler scheduler) {
        return execution -> {
            while(true) {   // 不停retry
                ExecutionResult<R> result = innerFn.apply(execution);
                // 超过retry上限或被cancel，则直接返回这一次的result
                if(retriesExceeded || execution.isCancelled(this))
                    return result;

                result = postExecute(execution, result);
                // 成功取得结果或被cancel，则直接返回这一次的result
                if(result.isComplete() || execution.isCancelled(this))
                    return result;

                // 到这里说明result没有正常完成
                try {
                    if(retryScheduledHandler != null)
                        retryScheduledHandler.handle(result, execution);

                    execution.setInterruptable(true);
                    // 下一次retry之前要先sleep
                    Thread.sleep(TimeUnit.NANOSECONDS.toMillis(result.getDelay()));
                } catch (InterruptedException e) {
                    if(!execution.isInterrupted())
                        Thread.currentThread().interrupt();
                    return ExecutionResult.exception(e);
                } finally {
                    execution.setInterruptable(false);
                }

                // 到这里说明sleep已完毕
                synchronized(execution.getLock()) {
                    // 还得检查是否已被cancel
                    if(execution.isCancelled(this))
                        return result;
                    // 为下一轮retry做初始化
                    execution = execution.copy();
                }

                if(retryHandler != null)
                    retryHandler.handle(result, execution);
            }
        };
    }

    /**
     * 对给定的innerFn进行装饰，增加retry功能（异步）
     */
    @Override
    public Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> applyAsync(
            Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> innerFn, Scheduler scheduler,
            FailsafeFuture<R> future) {
        return initialRequest -> {
            CompletableFuture<ExecutionResult<R>> promise = new CompletableFuture<>();
            AtomicReference<ExecutionResult<R>> previousResultRef = new AtomicReference<>();

            try {
                handleAsync(initialRequest, innerFn, scheduler, future, promise, previousResultRef);
            } catch (Throwable t) {
                promise.completeExceptionally(t);
            }
            return promise;
        };
    }

    public Object handleAsync(AsyncExecutionInternal<R> execution,
                              Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> innerFn, Scheduler scheduler,
                              FailsafeFuture<R> future, CompletableFuture<ExecutionResult<R>> promise,
                              AtomicReference<ExecutionResult<R>> previousResultRef) {
        ExecutionResult<R> previousResult = previousResultRef.get();
        if (retryHandler != null && !execution.isRecorded() && previousResult != null)
            retryHandler.handle(previousResult, execution);

        innerFn.apply(execution).whenComplete((result, error) -> {
            if(this.isValidResult(result, error, promise)) {
                // 超过retry上限或被cancel，则直接返回这一次的result
                if(retriesExceeded || execution.isCancelled(this))
                    promise.complete(result);
                else {
                    postExecuteAsync(execution, result, scheduler, future).whenComplete((postResult, postError) -> {
                        if(this.isValidResult(postResult, postError, promise)) {
                            synchronized(execution.getLock()) {
                                if(postResult.isComplete() || execution.isCancelled(this)) {
                                    promise.complete(postResult);
                                    return;
                                }

                                synchronized(future) {
                                    if(!future.isDone()) {
                                        try {
                                            if(retryScheduledHandler != null)
                                                retryScheduledHandler.handle(postResult, execution);

                                            previousResultRef.set(postResult);

                                            AsyncExecutionInternal<R> retryExecution = execution.copy();
                                            future.setExecution(retryExecution);
                                            Callable<Object> retryFn = () -> handleAsync(retryExecution, innerFn, scheduler, future, promise,
                                                    previousResultRef);
                                            Future<?> scheduledRetry = scheduler.schedule(retryFn, postResult.getDelay(),
                                                    TimeUnit.NANOSECONDS);
                                            future.cancelDependencies(this, false, null);
                                            future.setCancelFn(-1, (mayInterrupt, cancelResult) -> {
                                                scheduledRetry.cancel(mayInterrupt);
                                            });

                                            future.setCancelFn(this, (mayInterrupt, cancelResult) -> {
                                                promise.complete(cancelResult);
                                            });
                                        } catch (Throwable t) {
                                            promise.completeExceptionally(t);
                                        }
                                    }
                                }
                            }
                        }
                    });
                }
            }
        });
        return null;
    }

    /**
     * 检查结果是否为正常，如果有异常，或result为null，则将相应结果放入promise
     */
    boolean isValidResult(ExecutionResult<R> result, Throwable error, CompletableFuture<ExecutionResult<R>> promise) {
        if(error != null) {
            promise.completeExceptionally(error);
            return false;
        }else if(result == null) {  // 结果为null，不算正常完成
            promise.complete(null);
            return false;
        }
        return true;
    }

    @Override
    public ExecutionResult<R> onFailure(ExecutionContext<R> context, ExecutionResult<R> result) {
        if(failedAttemptHandler != null)
            failedAttemptHandler.handle(result, context);

        failedAttempts++;
        long delayNanos = lastDelayNanos;

        // 计算等待下一次retry的sleep时间
        Duration computedDelay = retryPolicy.computeDelay(context);
        if(computedDelay != null)
            delayNanos = computedDelay.toNanos();
        else {
            // 用随机值
            delayNanos = getFixedOrRandomDelayNanos(delayNanos);
            delayNanos = adjustForBackoff(context, delayNanos);
            lastDelayNanos = delayNanos;
        }

        if(delayNanos != 0)
            delayNanos = adjustForJitter(delayNanos);
        long elapsedNanos = context.getElapsedTime().toNanos();
        delayNanos = adjustForMaxDuration(delayNanos, elapsedNanos);

        // 计算结果
        boolean maxRetriesExceeded = config.getMaxRetries() != -1 && failedAttempts > config.getMaxRetries();
        boolean maxDurationExceeded = config.getMaxDuration() != null && elapsedNanos > config.getMaxDuration().toNanos();
        retriesExceeded = maxRetriesExceeded || maxDurationExceeded;
        boolean isAbortable = retryPolicy.isAbortable(result.getResult(), result.getException());
        boolean shouldRetry = !result.isSuccess() && !isAbortable && !retriesExceeded && config.allowsRetries();
        boolean completed = isAbortable || !shouldRetry;
        boolean success = completed && result.isSuccess() && !isAbortable;

        if(abortHandler != null && isAbortable)
            abortHandler.handle(result, context);
        else if(retriesExceededHandler != null && !success && retriesExceeded)
            retriesExceededHandler.handle(result, context);

        return result.with(delayNanos, completed, success);
    }

    @Override
    public CompletableFuture<ExecutionResult<R>> onFailureAsync(ExecutionContext<R> context, ExecutionResult<R> result,
                                                                Scheduler scheduler, FailsafeFuture<R> future) {
        return super.onFailureAsync(context, result.withNotComplete(), scheduler, future);
    }

    private long getFixedOrRandomDelayNanos(long delayNanos) {
        Duration delay = config.getDelay();
        Duration delayMin = config.getDelayMin();
        Duration delayMax = config.getDelayMax();

        if(delayNanos == 0 && delay != null && !delay.equals(Duration.ZERO))
            delayNanos = delay.toNanos();
        else if(delayMin != null && delayMax != null)
            delayNanos = RandomDelay.randomDelayInRange(delayMin.toNanos(), delayMax.toNanos(), Math.random());
        return delayNanos;
    }

    private long adjustForBackoff(ExecutionContext<R> context, long delayNanos) {
        if(context.getAttemptCount() != 1 && config.getMaxDelay() != null)
            delayNanos = (long) Math.min(delayNanos * config.getDelayFactor(), config.getMaxDelay().toNanos());
        return delayNanos;
    }

    private long adjustForJitter(long delayNanos) {
        if(config.getJitter() != null)
            delayNanos = RandomDelay.randomDelay(delayNanos, config.getJitter().toNanos(), Math.random());
        else if(config.getJitterFactor() > 0.0)
            delayNanos = RandomDelay.randomDelay(delayNanos, config.getJitterFactor(), Math.random());
        return delayNanos;
    }

    private long adjustForMaxDuration(long delayNanos, long elapsedNanos) {
        if(config.getMaxDuration() != null) {
            long maxRemainingDelay = config.getMaxDuration().toNanos() - elapsedNanos;
            delayNanos = Math.min(delayNanos, maxRemainingDelay < 0 ? 0 : maxRemainingDelay);
            if(delayNanos < 0)
                delayNanos = 0;
        }
        return delayNanos;
    }
}
