package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.CheckedRunnable;

import java.time.Duration;
import java.time.Instant;

/**
 * 任务运行时的上下文操作
 * @author liyibo
 * @date 2026-02-16 11:25
 */
public interface ExecutionContext<R> {

    /**
     * 设定任务被取消时的回调Runnable
     */
    void onCancel(CheckedRunnable cancelCallback);

    /**
     * 返回自从首次启动开始，经过的时间
     */
    Duration getElapsedTime();

    /**
     * 返回自从最近一次尝试启动开始，经过的时间（即单轮运行时间）
     */
    Duration getElapsedAttemptTime();

    /**
     * 记录attempt的执行次数（包括被阻止的retry，比如断路器打开）
     */
    int getAttemptCount();

    /**
     * 记录已完成执行的次数（被阻塞的执行不计入内，比如断路器打开）
     */
    int getExecutionCount();

    <T extends Throwable> T getLastException();

    R getLastResult();

    R getLastResult(R defaultValue);

    /**
     * 返回首次开始运行的时间点
     */
    Instant getStartTime();

    boolean isCancelled();

    /**
     * 当执行结果尚未被记录时，即表示执行的是第一次尝试，将返回true
     */
    boolean isFirstAttempt();

    /**
     * 当执行结果已被记录时，即表示执行的是retry，将返回true
     */
    boolean isRetry();
}
