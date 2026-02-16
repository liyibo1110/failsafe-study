package com.github.liyibo1110.failsafe.function;

import com.github.liyibo1110.failsafe.AsyncExecution;

/**
 * 可以抛异常的Supplier（异步执行）
 * @author liyibo
 * @date 2026-02-16 12:03
 */
@FunctionalInterface
public interface AsyncSupplier<R, T> {
    T get(AsyncExecution<R> execution) throws Exception;
}
