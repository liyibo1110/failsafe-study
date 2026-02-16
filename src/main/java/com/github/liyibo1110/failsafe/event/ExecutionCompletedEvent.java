package com.github.liyibo1110.failsafe.event;

import com.github.liyibo1110.failsafe.ExecutionContext;

/**
 * 对应了一次调用完成或者调用取消（即一次调用最终会产生一个ExecutionCompletedEvent）
 * @author liyibo
 * @date 2026-02-16 12:16
 */
public class ExecutionCompletedEvent<R> extends ExecutionEvent {
    private final R result;
    private final Throwable exception;

    public ExecutionCompletedEvent(R result, Throwable exception, ExecutionContext<R> context) {
        super(context);
        this.result = result;
        this.exception = exception;
    }

    public Throwable getException() {
        return exception;
    }

    public R getResult() {
        return result;
    }

    @Override
    public String toString() {
        return "ExecutionCompletedEvent[" + "result=" + result + ", exception=" + exception + ']';
    }
}
