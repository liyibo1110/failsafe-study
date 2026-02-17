package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.ExecutionContext;
import com.github.liyibo1110.failsafe.Policy;
import com.github.liyibo1110.failsafe.internal.EventHandler;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * 根据policy处理执行过程和执行结果，包含执行前和执行后的行为。
 * 每个具体的policyExecutor实现自行判断执行结果是成功还是失败
 * @author liyibo
 * @date 2026-02-17 18:46
 */
public abstract class PolicyExecutor<R> {
    /** 当前这个policy的位置下标 */
    private final int policyIndex;

    private final FailurePolicy<R> failurePolicy;
    private final EventHandler<R> successHandler;
    private final EventHandler<R> failureHandler;

    protected PolicyExecutor(Policy<R> policy, int policyIndex) {
        this.policyIndex = policyIndex;
        this.failurePolicy = policy instanceof FailurePolicy<R> ? (FailurePolicy<R>)policy : null;
        this.successHandler = EventHandler.ofExecutionCompleted(policy.getConfig().getSuccessListener());
        this.failureHandler = EventHandler.ofExecutionCompleted(policy.getConfig().getFailureListener());
    }

    public int getPolicyIndex() {
        return policyIndex;
    }

    /**
     * 实现类按需自行实现
     */
    protected ExecutionResult<R> preExecute() {
        return null;
    }

    /**
     * 实现类按需自行实现
     */
    protected CompletableFuture<ExecutionResult<R>> preExecuteAsync(Scheduler scheduler, FailsafeFuture<R> future) {
        ExecutionResult<R> result = this.preExecute();
        return result == null ? null : CompletableFuture.completedFuture(result);
    }

    /**
     * 重要：对原始（上一层）的Function进行装饰，增加此PolicyExecutor的自定义增强逻辑（preExecute()和postExecute()）
     */
    public Function<SyncExecutionInternal<R>, ExecutionResult<R>> apply(Function<SyncExecutionInternal<R>, ExecutionResult<R>> innerFn,
                                                                        Scheduler scheduler) {
        return execution -> {
            ExecutionResult<R> result = preExecute();
            if(result != null) {
                execution.preExecute();
                return result;
            }
            return postExecute(execution, innerFn.apply(execution));
        };
    }

    /**
     * 重要：对原始（上一层）的Function进行装饰，增加此PolicyExecutor的自定义增强逻辑（preExecute()和postExecute()）
     */
    public Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> applyAsync(
            Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> innerFn, Scheduler scheduler,
            FailsafeFuture<R> future) {
        return execution -> {
            CompletableFuture<ExecutionResult<R>> promise = new CompletableFuture<>();
            Runnable runnable = () -> innerFn.apply(execution)
                    .thenCompose(r -> r == null ? ExecutionResult.nullFuture() : postExecuteAsync(execution, r, scheduler, future))
                    .whenComplete((postResult, postError) -> {
                        if(postError == null)
                            promise.complete(postResult);
                        else
                            promise.completeExceptionally(postError);
                    });

            // 异步版本，需要在这里进行record
            if(!execution.isRecorded()) {
                CompletableFuture<ExecutionResult<R>> preResult = preExecuteAsync(scheduler, future);
                if(preResult != null) {
                    preResult.whenComplete((result, error) -> {
                       if(error != null) {
                           promise.completeExceptionally(error);
                       }else if(result != null) {
                           if(result.isNonResult()) {
                               runnable.run();
                           }else {
                               execution.preExecute();
                               promise.complete(result);
                           }
                       }else {
                           promise.complete(null);
                       }
                    });
                }
            }

            runnable.run();
            return promise;
        };
    }

    /**
     * 实现类按需自行实现
     */
    public ExecutionResult<R> postExecute(ExecutionInternal<R> execution, ExecutionResult<R> result) {
        execution.recordAttempt();
        if(this.isFailure(result)) { // 判定为失败
            result = this.onFailure(execution, result.withException()); // 直接覆盖传来的result
            this.handleFailure(result, execution);
        }else {
            result = result.withSuccess();
            this.onSuccess(result);
            this.handleSuccess(result, execution);
        }
        return result;
    }

    protected synchronized CompletableFuture<ExecutionResult<R>> postExecuteAsync(AsyncExecutionInternal<R> execution,
                                                                                  ExecutionResult<R> result, Scheduler scheduler,
                                                                                  FailsafeFuture<R> future) {
        CompletableFuture<ExecutionResult<R>> postFuture = null;
        if(!execution.isAsyncExecution() || !execution.isPostExecuted(policyIndex)) {
            execution.recordAttempt();
            if(this.isFailure(result)) {
                postFuture = this.onFailureAsync(execution, result.withException(), scheduler, future)
                        .whenComplete((postResult, error) -> handleFailure(postResult, execution));
            }else {
                result = result.withSuccess();
                this.onSuccess(result);
                this.handleSuccess(result, execution);
                postFuture = CompletableFuture.completedFuture(result);
            }

            if(execution.isAsyncExecution())
                execution.setPostExecuted(policyIndex);
        }

        return postFuture;
    }

    protected boolean isFailure(ExecutionResult<R> result) {
        if(result.isNonResult())
            return false;
        else if(failurePolicy != null)
            return failurePolicy.isFailure(result.getResult(), result.getException());
        else
            return result.getException() != null;
    }

    /**
     * 同步运行判定为成功的回调
     */
    protected void onSuccess(ExecutionResult<R> result) {

    }

    /**
     * 同步运行判定为失败的回调
     */
    protected ExecutionResult<R> onFailure(ExecutionContext<R> context, ExecutionResult<R> result) {
        return result;
    }

    protected CompletableFuture<ExecutionResult<R>> onFailureAsync(ExecutionContext<R> context, ExecutionResult<R> result,
                                                                   Scheduler scheduler, FailsafeFuture<R> future) {
        try {
            return CompletableFuture.completedFuture(onFailure(context, result));
        } catch (Throwable t) {
            CompletableFuture<ExecutionResult<R>> r = new CompletableFuture<>();
            r.completeExceptionally(t);
            return r;
        }
    }

    /**
     * 成功后发消息
     */
    private void handleSuccess(ExecutionResult<R> result, ExecutionContext<R> context) {
        if(successHandler != null && result.isComplete())
            successHandler.handle(result, context);
    }

    /**
     * 失败后发消息
     */
    private void handleFailure(ExecutionResult<R> result, ExecutionContext<R> context) {
        if(failureHandler != null && result.isComplete())
            failureHandler.handle(result, context);
    }
}
