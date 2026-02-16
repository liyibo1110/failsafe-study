package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的Runnable（异步执行）
 * @author liyibo
 * @date 2026-02-16 12:00
 */

import com.github.liyibo1110.failsafe.AsyncExecution;

@FunctionalInterface
public interface AsyncRunnable<R> {
    void run(AsyncExecution<R> execution) throws Exception;
}
