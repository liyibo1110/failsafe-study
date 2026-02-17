package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.AsyncExecution;

/**
 * 封装了只在内部会被调用的异步API
 * @author liyibo
 * @date 2026-02-17 22:06
 */
public interface AsyncExecutionInternal<R> extends ExecutionInternal<R>, AsyncExecution<R> {

    /**
     * execution是否是一个异步execution
     */
    boolean isAsyncExecution();

    /**
     * 是否以调用公共的AsyncExecution的complete方法
     */
    boolean isRecorded();

    /**
     * 在给定的policyIndex上设置为已运行postExecute
     */
    void setPostExecuted(int policyIndex);

    /**
     * 判断给定的policyIndex是否postExecute运行过
     */
    boolean isPostExecuted(int policyIndex);

    AsyncExecutionInternal<R> copy();
}
