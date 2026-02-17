package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.spi.AsyncExecutionInternal;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.FailsafeFuture;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;
import com.github.liyibo1110.failsafe.spi.Scheduler;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

/**
 * AsyncExecution和AsyncExecutionInternal接口的实现
 * @author liyibo
 * @date 2026-02-17 22:13
 */
final class AsyncExecutionImpl<R> extends ExecutionImpl<R> implements AsyncExecutionInternal<R> {
    /* 跨越attempt涉及的相关字段 */
    private final FailsafeFuture<R> future;
    private final boolean asyncExecution;
    private Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> outerFn;

    /* 每轮attempt涉及的相关字段 */

    /** policy executor是否完成了post execution */
    private final boolean[] policyPostExecuted = new boolean[policyExecutors.size()];

    /** 调用结果是否已被记录过 */
    private volatile boolean recorded;

    AsyncExecutionImpl(List<Policy<R>> policies, Scheduler scheduler, FailsafeFuture<R> future, boolean asyncExecution,
                       Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> innerFn) {
        super(policies);
        this.future = future;
        this.asyncExecution = asyncExecution;

        outerFn = asyncExecution ? Functions.toExecutionAware(innerFn) : innerFn;
        outerFn = Functions.toAsync(outerFn, scheduler, future);    // 在这里终于将层层包装的supplier异步运行了（delay为0，初次没有延时）

        // policy套娃
        for(PolicyExecutor<R> policyExecutor : policyExecutors) {
            outerFn = policyExecutor.applyAsync(outerFn, scheduler, future);
        }
    }

    private AsyncExecutionImpl(AsyncExecutionImpl<R> execution) {
        super(execution);
        outerFn = execution.outerFn;
        future = execution.future;
        asyncExecution = execution.asyncExecution;
    }

    @Override
    public void complete() {
        // 不能重复执行complete
        Assert.state(!recorded, "The most recent execution has already been recorded or completed");
        recorded = true;

        synchronized(future) {
            ExecutionResult<R> result = this.result != null ? this.result : ExecutionResult.none();
            this.complete(this.postExecute(result), null);
        }
    }

    @Override
    public boolean isComplete() {
        return completed;
    }

    public void record(R result, Throwable t) {
        // 不能重复执行record
        Assert.state(!recorded, "The most recent execution has already been recorded or completed");
        recorded = true;

        synchronized(future) {
            if(!attemptRecorded) {
                Assert.state(!completed, "Execution has already been completed");
                record(new ExecutionResult<>(result, t));
            }
            executeAsync();
        }
    }

    @Override
    public void recordResult(R result) {
        record(result, null);
    }

    @Override
    public void recordException(Throwable exception) {
        record(null, exception);
    }

    @Override
    public boolean isAsyncExecution() {
        return asyncExecution;
    }

    @Override
    public boolean isRecorded() {
        return recorded;
    }

    @Override
    public synchronized void setPostExecuted(int policyIndex) {
        policyPostExecuted[policyIndex] = true;
    }

    @Override
    public synchronized boolean isPostExecuted(int policyIndex) {
        return policyPostExecuted[policyIndex];
    }

    @Override
    public AsyncExecutionInternal<R> copy() {
        return new AsyncExecutionImpl<>(this);
    }

    void executeAsync() {
        outerFn.apply(this).whenComplete(this::complete);
    }

    private void complete(ExecutionResult<R> result, Throwable t) {
        if(result == null && t == null)
            return;
        completed = true;
        if(!future.isDone()) {
            if(result != null) {
                future.completeResult(result);
            }else {
                if(t instanceof CompletionException)
                    t = t.getCause();
                future.completeResult(ExecutionResult.exception(t));
            }
        }
    }
}
