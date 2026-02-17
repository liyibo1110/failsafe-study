package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.ExecutionContext;

/**
 * 封装了只在内部会被调用的API
 * @author liyibo
 * @date 2026-02-17 12:46
 */
public interface ExecutionInternal<R> extends ExecutionContext<R> {

    /**
     * 返回已被record的运行结果
     */
    ExecutionResult<R> getResult();

    /**
     * 在用户的业务方法执行之前调用的pre方法
     */
    void preExecute();

    /**
     * 是否执行过了preExecute()方法
     */
    boolean isPreExecuted();

    /**
     * 记录一次执行尝试，该尝试可能对应一个执行结果。
     * 异步执行的结果将单独记录。
     */
    void recordAttempt();

    /**
     * 如果执行已预先执行，且结果尚未记录，则记录结果。
     */
    void record(ExecutionResult<R> result);

    /**
     * 将执行标记为：已从外部取消，这将取消所有policy的挂起执行
     */
    boolean cancel();

    void cancel(PolicyExecutor<R> policyExecutor);

    /**
     * 返回给定的PolicyExecutor的执行，是否已被取消
     */
    boolean isCancelled(PolicyExecutor<R> policyExecutor);

    /**
     * 返回一个在所有执行尝试中通用的锁对象。
     * 在变更执行时，可用于防止竞争条件。
     */
    Object getLock();

    /**
     * 返回最近尝试执行的记录
     */
    ExecutionInternal<R> getLatest();
}
