package com.github.liyibo1110.failsafe.function;

import com.github.liyibo1110.failsafe.ExecutionContext;

/**
 * 带ExecutionContext（即运行上下文传递）的Supplier
 * @author liyibo
 * @date 2026-02-16 11:54
 */
@FunctionalInterface
public interface ContextualSupplier<R, T> {
    T get(ExecutionContext<R> context) throws Throwable;
}
