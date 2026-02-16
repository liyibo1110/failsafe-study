package com.github.liyibo1110.failsafe.event;

import com.github.liyibo1110.failsafe.ExecutionContext;

import java.time.Duration;

/**
 * 已安排要执行的运行，会在延迟一定时间后运行
 * @author liyibo
 * @date 2026-02-16 12:18
 */
public class ExecutionScheduledEvent<R> extends ExecutionEvent {
    private final R result;
    private final Throwable exception;
    private final Duration delay;

    public ExecutionScheduledEvent(R result, Throwable exception, Duration delay, ExecutionContext<R> context) {
        super(context);
        this.result = result;
        this.exception = exception;
        this.delay = delay;
    }

    public Throwable getLastException() {
        return exception;
    }

    public R getLastResult() {
        return result;
    }

    public Duration getDelay() {
        return delay;
    }

    @Override
    public String toString() {
        return "ExecutionScheduledEvent[" + "result=" + result + ", exception=" + exception + ", delay=" + delay + ']';
    }
}
