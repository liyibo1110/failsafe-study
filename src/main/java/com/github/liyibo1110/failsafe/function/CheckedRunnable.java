package com.github.liyibo1110.failsafe.function;

/**
 * 可以抛异常的Runnable
 * @author liyibo
 * @date 2026-02-16 11:24
 */
@FunctionalInterface
public interface CheckedRunnable {
    void run() throws Throwable;
}
