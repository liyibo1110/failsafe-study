package com.github.liyibo1110.failsafe;

/**
 * 一个可以执行failsafe execution，且可以取消的调用。
 * 取消操作会传播到任何已注册的cancelCallback，这对于和支持取消操作的库集成会非常有用。
 * 要执行可取消的异步执行，请使用FailsafeExecutor的异步方法。
 * @author liyibo
 * @date 2026-02-17 16:39
 */
public interface Call<R> {

    /**
     * 执行execution，直到返回成功结果，或超出配置的policy
     */
    R execute();

    boolean cancel(boolean mayInterruptIfRunning);

    boolean isCancelled();
}
