package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的Supplier
 * @author liyibo
 * @date 2026-02-16 11:20
 */
@FunctionalInterface
public interface CheckedSupplier<T> {
    T get() throws Throwable;
}
