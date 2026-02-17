package com.github.liyibo1110.failsafe.event;

import com.github.liyibo1110.failsafe.ExecutionContext;

/**
 * 对应了一次attempt运行调用（即一次尝试最终会产生一个ExecutionAttemptedEvent）
 * @author liyibo
 * @date 2026-02-16 12:13
 */
public class ExecutionAttemptedEvent<R> extends ExecutionEvent {
    private final R result;
    private final Throwable exception;

    public ExecutionAttemptedEvent(R result, Throwable exception, ExecutionContext<R> context) {
        super(context);
        this.result = result;
        this.exception = exception;
    }

    public Throwable getLastException() {
        return exception;
    }

    public R getLastResult() {
        return result;
    }

    @Override
    public String toString() {
        return "ExecutionAttemptedEvent[" + "result=" + result + ", exception=" + exception + ']';
    }
}
