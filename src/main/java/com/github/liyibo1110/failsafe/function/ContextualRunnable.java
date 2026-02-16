package com.github.liyibo1110.failsafe.function;

import com.github.liyibo1110.failsafe.ExecutionContext;

/**
 * 带ExecutionContext（即运行上下文传递）的Runnable
 * @author liyibo
 * @date 2026-02-16 11:53
 */
@FunctionalInterface
public interface ContextualRunnable<R> {
    void run(ExecutionContext<R> context) throws Throwable;
}
