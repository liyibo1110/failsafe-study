package com.github.liyibo1110.failsafe;

/**
 * 任务运行时的上下文操作（异步扩展版）
 * @author liyibo
 * @date 2026-02-16 11:55
 */
public interface AsyncExecution<R> extends ExecutionContext<R> {
    /**
     * 完成执行，并返回相关的CompletableFuture对象
     */
    void complete();

    boolean isComplete();

    /**
     * 记录执行结果或者异常，如果需要，则根据配置的Policy触发failsafe处理。
     * 如果Policy无法进行或已完成，则将生成的CompletableFuture触发完成。
     */
    void record(R result, Throwable t);

    void recordResult(R result);

    void recordException(Throwable t);
}
