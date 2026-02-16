package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的Predicate
 * @author liyibo
 * @date 2026-02-16 11:21
 */
@FunctionalInterface
public interface CheckedPredicate<T> {
    boolean test(T t) throws Throwable;
}
