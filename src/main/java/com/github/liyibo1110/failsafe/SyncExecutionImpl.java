package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;
import com.github.liyibo1110.failsafe.spi.Scheduler;
import com.github.liyibo1110.failsafe.spi.SyncExecutionInternal;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/**
 * SyncExecution和SyncExecutionInternal接口的实现
 * @author liyibo
 * @date 2026-02-17 16:37
 */
final class SyncExecutionImpl<R>  extends ExecutionImpl<R> implements SyncExecutionInternal<R> {

    /* 跨越attempt涉及的相关字段 */

    /** 可选的FailsafeExecutor */
    private final FailsafeExecutor<R> executor;

    /** 可选的Call */
    private final CallImpl<R> call;

    /** 执行开始时的最外层的函数 */
    private Function<SyncExecutionInternal<R>, ExecutionResult<R>> outerFn;

    /** 可中断的execution线程 */
    private final Thread executionThread;

    /** 是否可被中断 */
    private final AtomicBoolean interruptable;

    /** 是否被中断 */
    private final AtomicBoolean interrupted;


    /* 每轮attempt涉及的相关字段 */

    /** 本轮要延迟执行的纳秒数 */
    private volatile long delayNanos;

    /**
     * 创建standalone版本的execution（即只用来单独跑一个execution）
     */
    SyncExecutionImpl(List<? extends Policy<R>> policies) {
        super(policies);
        executor = null;
        call = null;
        interruptable = new AtomicBoolean();
        interrupted = new AtomicBoolean();
        executionThread = Thread.currentThread();
        this.preExecute();
    }

    /**
     * 根据给定的FailsafeExecutor来创建对应的SyncExecutionImpl（直接用FailsafeExecutor的policy）
     */
    SyncExecutionImpl(FailsafeExecutor<R> executor, Scheduler scheduler, CallImpl<R> call,
                      Function<SyncExecutionInternal<R>, ExecutionResult<R>> innerFn) {
        super(executor.policies);
        this.executor = executor;
        this.call = call;
        interruptable = new AtomicBoolean();
        interrupted = new AtomicBoolean();
        executionThread = Thread.currentThread();
        if(call != null)
            call.setExecution(this);    // 双向绑定
        this.outerFn = innerFn;
        for(PolicyExecutor<R> policyExecutor : policyExecutors)
            outerFn = policyExecutor.apply(outerFn, scheduler); // 循环修饰outerFn，增加所有policy功能
    }

    /**
     * 用指定的SyncExecutionImpl构造新的SyncExecutionImpl（用于首次失败了，要进行下一次attempt）
     */
    private SyncExecutionImpl(SyncExecutionImpl<R> execution) {
        super(execution);
        executor = execution.executor;
        call = execution.call;
        interruptable = execution.interruptable;
        interrupted = execution.interrupted;
        executionThread = execution.executionThread;
        if(call != null)
            call.setExecution(this);
    }

    @Override
    public void complete() {
        postExecute(ExecutionResult.none());
    }

    @Override
    public boolean isComplete() {
        return completed;
    }

    @Override
    public Duration getDelay() {
        return Duration.ofNanos(delayNanos);
    }

    @Override
    public void record(R result, Throwable exception) {
        this.preExecute();  // 默认就是开始计时
        /**
         * 这里还有一套postExecute逻辑，最终就是调用所有policyExecutor的postExecute，来修改ExecutionResult对象里的值
         **/
        postExecute(new ExecutionResult<>(result, exception));
    }

    @Override
    public void recordResult(R result) {
        preExecute();
        postExecute(new ExecutionResult<>(result, null));
    }

    @Override
    public void recordException(Throwable exception) {
        preExecute();
        postExecute(new ExecutionResult<>(null, exception));
    }

    @Override
    public synchronized void preExecute() {
        if(isStandalone()) {    // 一般都不是这个模式
            attemptRecorded = false;
            cancelledIndex = Integer.MIN_VALUE;
            interrupted.set(false);
        }
        super.preExecute();
        interruptable.set(true);
    }

    @Override
    synchronized ExecutionResult<R> postExecute(ExecutionResult<R> result) {
        result = super.postExecute(result);
        delayNanos = result.getDelay();
        return result;
    }

    @Override
    public boolean isInterrupted() {
        return interrupted.get();
    }

    @Override
    public void setInterruptable(boolean interruptable) {
        this.interruptable.set(interruptable);
    }

    @Override
    public void interrupt() {
        synchronized(getLock()) {
            if(interruptable.get()) {
                interrupted.set(true);
                executionThread.interrupt();
            }
        }
    }

    private boolean isStandalone() {
        return executor == null;
    }

    @Override
    public SyncExecutionImpl<R> copy() {
        return isStandalone() ? this : new SyncExecutionImpl<>(this);
    }

    /**
     * 重要：同步地执行一个execution
     */
    R executeSync() {
        ExecutionResult<R> result = outerFn.apply(this);    // 干活了
        completed = result.isComplete();
        executor.completionHandler.accept(result, this);    // 发运行结果通知
        Throwable t = result.getException();
        if(t != null) { // 结果是异常，则直接抛异常
            if(t instanceof RuntimeException)
                throw (RuntimeException)t;
            if(t instanceof Error)
                throw (Error)t;
            throw new FailsafeException(t);
        }
        return result.getResult();
    }
}
