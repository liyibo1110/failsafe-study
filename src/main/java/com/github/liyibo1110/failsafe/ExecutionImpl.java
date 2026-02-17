package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.CheckedRunnable;
import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.spi.ExecutionInternal;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * ExecutionContext和ExecutionInternal接口的实现
 * 本质是执行状态机的基类，负责：
 * 1、attempt计数
 * 2、结果记录
 * 3、取消状态
 * 4、delay
 * @author liyibo
 * @date 2026-02-17 13:34
 */
class ExecutionImpl<R> implements ExecutionInternal<R> {
    /* 跨越attempt涉及的相关字段 */
    final List<PolicyExecutor<R>> policyExecutors;

    /** 首次执行开始的时间点 */
    private volatile Instant startTime;

    /** 尝试次数 */
    private final AtomicInteger attempts;

    /** 完成运行的次数 */
    private final AtomicInteger executions;

    /** 最近一次的execution */
    private final AtomicReference<ExecutionInternal<R>> latest;


    /* 每轮attempt涉及的相关字段 */

    /** 上次尝试的运行结果 */
    private final ExecutionResult<R> previousResult;

    /** 当前尝试的运行结果 */
    volatile ExecutionResult<R> result;

    /** 最近一次尝试的开始时间点 */
    private volatile Instant attemptStartTime;

    /** PolicyExecutor的下标，指的是取消运行的哪个PolicyExecutor，默认值表示没有取消 */
    volatile int cancelledIndex = Integer.MIN_VALUE;

    /** 外部用户提供的callback，在execution被取消时调用 */
    volatile CheckedRunnable cancelCallback;

    /** 是否执行过了preExecuted */
    private volatile boolean preExecuted;

    /** 这次尝试是否被记录 */
    volatile boolean attemptRecorded;

    /** 是否通过了所有的policy */
    volatile boolean completed;

    ExecutionImpl(List<? extends Policy<R>> policies) {
        policyExecutors = new ArrayList<>(policies.size());
        attempts = new AtomicInteger();
        executions = new AtomicInteger();
        latest = new AtomicReference<>(this);
        previousResult = null;

        // 创建policy executors
        ListIterator<? extends Policy<R>> policyIterator = policies.listIterator(policies.size());
        for(int i = 0; policyIterator.hasPrevious(); i++) { // 反向填充，越后面的policy越在前面先执行
            Policy<R> policy = Assert.notNull(policyIterator.previous(), "policies");
            PolicyExecutor<R> policyExecutor = policy.toExecutor(i);
            policyExecutors.add(policyExecutor);
        }
    }

    ExecutionImpl(ExecutionImpl<R> execution) {
        policyExecutors = execution.policyExecutors;
        startTime = execution.startTime;
        attempts = execution.attempts;
        executions = execution.executions;
        latest = execution.latest;
        latest.set(this);
        previousResult = execution.result;
    }

    /**
     * 只用来测试
     */
    ExecutionImpl(ExecutionResult<R> previousResult) {
        policyExecutors = null;
        attempts = new AtomicInteger();
        executions = new AtomicInteger();
        latest = new AtomicReference<>(this);
        this.previousResult = previousResult;
    }

    @Override
    public ExecutionResult<R> getResult() {
        return result;
    }

    @Override
    public void onCancel(CheckedRunnable cancelCallback) {
        this.cancelCallback = cancelCallback;
    }

    /**
     * 这里的实现负责开启计时
     */
    @Override
    public synchronized void preExecute() {
        if(!preExecuted) {
            attemptStartTime = Instant.now();
            if(startTime == null)
                startTime = attemptStartTime;
            preExecuted = true;
        }
    }

    @Override
    public boolean isPreExecuted() {
        return preExecuted;
    }

    @Override
    public synchronized void recordAttempt() {
        if(!attemptRecorded) {
            attempts.incrementAndGet();
            attemptRecorded = true;
        }
    }

    /**
     * 其内部会尝试调用recordAttempt方法
     */
    @Override
    public synchronized void record(ExecutionResult<R> result) {
        if(preExecuted && !attemptRecorded) {
            this.recordAttempt();
            executions.incrementAndGet();
            this.result = result;
        }
    }

    /**
     * 其内部会调用record方法，并针对所有配置的policy对结果进行层层处理，最终返回所有policy的结果是否完成
     */
    synchronized ExecutionResult<R> postExecute(ExecutionResult<R> result) {
        Assert.state(!completed, "Execution has already been completed");
        boolean allComplete = true;
        for(PolicyExecutor<R> policyExecutor : policyExecutors) {
            result = policyExecutor.postExecute(this, result);
            allComplete = allComplete && result.isComplete();
        }
        completed = allComplete;
        return result;
    }

    /**
     * 被外部用户调用，最终返回是否成功cancel（之前没有被cancel + 任务不是完成状态）
     */
    @Override
    public boolean cancel() {
        boolean cancelled = isCancelled();
        if(!cancelled) {
            cancelledIndex = Integer.MAX_VALUE; // 用户的cancel，index值为最大
            if(cancelCallback != null) {
                try {
                    cancelCallback.run();
                } catch (Throwable ignore) {
                    // nothing to do
                }
            }
        }
        return !cancelled && !completed;
    }

    /**
     * 被某个PolicyExecutor判定为cancel
     */
    @Override
    public void cancel(PolicyExecutor<R> policyExecutor) {
        cancelledIndex = policyExecutor.getPolicyIndex();
        if(cancelCallback != null) {
            try {
                cancelCallback.run();
            } catch (Throwable ignore) {
                // nothing to do
            }
        }
    }

    @Override
    public boolean isCancelled() {
        return cancelledIndex > Integer.MIN_VALUE;
    }

    /**
     * 对于当前传入的PolicyExecutor，任务是否已被取消（这里还没有学习到Policy的任何细节，个人猜测PolicyIndex实际顺序是递减的）
     */
    @Override
    public boolean isCancelled(PolicyExecutor<R> policyExecutor) {
        return cancelledIndex > policyExecutor.getPolicyIndex();
    }

    @Override
    public Object getLock() {
        return latest;
    }

    @Override
    public ExecutionInternal<R> getLatest() {
        return latest.get();
    }

    @Override
    public Duration getElapsedTime() {
        return startTime == null ? Duration.ZERO : Duration.between(startTime, Instant.now());
    }

    @Override
    public Duration getElapsedAttemptTime() {
        return attemptStartTime == null ? Duration.ZERO : Duration.between(attemptStartTime, Instant.now());
    }

    @Override
    public int getAttemptCount() {
        return attempts.get();
    }

    @Override
    public int getExecutionCount() {
        return executions.get();
    }

    @Override
    public <T extends Throwable> T getLastException() {
        ExecutionResult<R> r = result != null ? result : previousResult;
        return r == null ? null : (T)r.getException();
    }

    @Override
    public R getLastResult() {
        ExecutionResult<R> r = result != null ? result : previousResult;
        return r == null ? null : r.getResult();
    }

    @Override
    public R getLastResult(R defaultValue) {
        ExecutionResult<R> r = result != null ? result : previousResult;
        return r == null ? defaultValue : r.getResult();
    }

    @Override
    public Instant getStartTime() {
        return startTime;
    }

    /**
     * 当前是否为首次尝试
     */
    @Override
    public boolean isFirstAttempt() {
        // 有点小细节
        return attempts.get() == (!attemptRecorded ? 0 : 1);
    }

    /**
     * 当前是否为重试
     */
    @Override
    public boolean isRetry() {
        return attempts.get() > (!attemptRecorded ? 0 : 1);
    }

    @Override
    public String toString() {
        return "[" + "attempts=" + attempts + ", executions=" + executions + ", lastResult=" + getLastResult()
                + ", lastException=" + getLastException() + ']';
    }
}
