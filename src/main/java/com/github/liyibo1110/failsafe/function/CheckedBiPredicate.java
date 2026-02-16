package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的BiPredicate
 * @author liyibo
 * @date 2026-02-16 11:23
 */
@FunctionalInterface
public interface CheckedBiPredicate<T, U> {
    boolean test(T t, U u) throws Throwable;
}
