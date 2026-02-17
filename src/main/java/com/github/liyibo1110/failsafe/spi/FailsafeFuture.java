package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.ExecutionContext;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;

/**
 * 直接继承了CompletableFuture（没有用组合之类的方式，因为继承可以直接复用父类的thenApply、thenCompose和exceptionally的，不用重新包装），作用是：
 * 1、统一了完成入口（覆盖了complete和completeExceptionally，转成了completeResult(ExecutionResult)）
 * 2、作为取消传播的中枢（用户取消一个Future时，所有policy executor都会收到取消信号，timeout/retry/fallback等功能都会被打断）
 * 3、策略级取消回调注册（每个PolicyExecutor可以注册setCancelFn(policyIndex, fn)，表示如果future被取消了，该如何取消我的子任务）
 * @author liyibo
 * @date 2026-02-18 00:06
 */
public class FailsafeFuture<R> extends CompletableFuture<R> {
    /** 完成时的处理器 */
    private final BiConsumer<ExecutionResult<R>, ExecutionContext<R>> completionHandler;

    /** 最近参数运行的execution */
    private ExecutionInternal<R> newestExecution;

    /** 按照降序排列，每个policyIndex在取消时，对应的取消函数 */
    private Map<Integer, BiConsumer<Boolean, ExecutionResult<R>>> cancelFunctions;

    /** 是否已经发生带中断的取消 */
    private boolean cancelledWithInterrupt;

    public FailsafeFuture(BiConsumer<ExecutionResult<R>, ExecutionContext<R>> completionHandler) {
        this.completionHandler = completionHandler;
    }

    @Override
    public synchronized boolean complete(R value) {
        return this.completeResult(ExecutionResult.success(value));
    }

    @Override
    public synchronized boolean completeExceptionally(Throwable exception) {
        return this.completeResult(ExecutionResult.exception(exception));
    }

    /**
     * 取消这次调用，需要所有policy executor都要收到取消信号，timeout/retry/fallback等功能都会被打断
     */
    @Override
    public synchronized boolean cancel(boolean mayInterruptIfRunning) {
        if(isDone())
            return false;

        this.cancelledWithInterrupt = mayInterruptIfRunning;
        newestExecution.cancel();
        boolean cancelResult = super.cancel(mayInterruptIfRunning);
        // 取消所有，因为参数1传的是null
        this.cancelDependencies(null, mayInterruptIfRunning, null);
        ExecutionResult<R> result = ExecutionResult.exception(new CancellationException());
        super.completeExceptionally(result.getException());
        completionHandler.accept(result, newestExecution);
        newestExecution = null;
        cancelFunctions = null;
        return cancelResult;
    }

    /**
     * 统一覆盖了complete和completeExceptionally方法，计算结果交由completionHandler来处理
     * 最终返回是否已完成
     */
    public synchronized boolean completeResult(ExecutionResult<R> result) {
        if(isDone())
            return false;
        Throwable t = result.getException();
        boolean completed;
        if(t == null)
            completed = super.complete(result.getResult());
        else
            completed = super.completeExceptionally(t);
        if(completed)
            completionHandler.accept(result, newestExecution);
        newestExecution = null;
        cancelFunctions = null;
        return completed;
    }

    /**
     * 通知指定的policy executor执行取消（要有cancelFunctions才会执行取消动作）
     */
    public synchronized void cancelDependencies(PolicyExecutor<R> cancellingPolicyExecutor, boolean mayInterrupt,
                                                ExecutionResult<R> cancelResult) {
        if(cancelFunctions != null) {
            int cancellingPolicyIndex = cancellingPolicyExecutor == null ? Integer.MAX_VALUE : cancellingPolicyExecutor.getPolicyIndex();
            var iter = cancelFunctions.entrySet().iterator();

            while(iter.hasNext()) {
                var entry = iter.next();
                if(cancellingPolicyIndex > entry.getKey()) {
                    try {
                        entry.getValue().accept(mayInterrupt, cancelResult);
                    } catch (Exception ignore) {
                        // nothing to do
                    }
                    iter.remove();
                }
            }
        }
    }

    public synchronized void setExecution(ExecutionInternal<R> execution) {
        this.newestExecution = execution;
    }

    public synchronized void setCancelFn(int policyIndex, BiConsumer<Boolean, ExecutionResult<R>> cancelFn) {
        if(cancelFunctions == null)
            cancelFunctions = new TreeMap<>(Collections.reverseOrder());
        cancelFunctions.put(policyIndex, cancelFn);
    }

    public synchronized void setCancelFn(PolicyExecutor<R> policyExecutor, BiConsumer<Boolean, ExecutionResult<R>> cancelFn) {
        this.setCancelFn(policyExecutor.getPolicyIndex(), cancelFn);
    }

    /**
     * 将之前的任何取消操作传递给Future对象，要么立即取消，要么设置一个取消函数以便稍后取消
     */
    public synchronized void propagateCancellation(Future<R> future) {
        if(isCancelled())
            future.cancel(cancelledWithInterrupt);
        else
            setCancelFn(-2, (mayInterrupt, cancelResult) -> future.cancel(mayInterrupt));
    }
}

