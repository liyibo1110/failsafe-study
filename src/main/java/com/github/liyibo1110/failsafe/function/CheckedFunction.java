package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的Function
 * @author liyibo
 * @date 2026-02-16 11:23
 */
@FunctionalInterface
public interface CheckedFunction<T, R> {
    R apply(T t) throws Throwable;
}
