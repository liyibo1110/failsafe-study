package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的Consumer
 * @author liyibo
 * @date 2026-02-16 11:22
 */
@FunctionalInterface
public interface CheckedConsumer<T> {
    void accept(T t) throws Throwable;
}
