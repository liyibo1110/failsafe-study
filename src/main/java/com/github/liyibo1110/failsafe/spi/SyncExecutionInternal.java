package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.Execution;

/**
 * 封装了只在内部会被调用的API（同步才会用到）
 * @author liyibo
 * @date 2026-02-17 13:31
 */
public interface SyncExecutionInternal<R> extends ExecutionInternal<R>, Execution<R> {

    /**
     * 当前是否被interrupt
     */
    boolean isInterrupted();

    /**
     * 设置是否被interrupt
     */
    void setInterruptable(boolean interruptable);

    /**
     * 中断execution
     */
    void interrupt();

    /**
     * 如果SyncExecutionInternal不是独立的，则返回其新副本，
     * 否则，由于独立执行是从外部引用的且无法被替换，因此只能返回该对象本身。
     */
    SyncExecutionInternal<R> copy();
}
