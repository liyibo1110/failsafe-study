package com.github.liyibo1110.failsafe.event;

import com.github.liyibo1110.failsafe.ExecutionContext;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * 包含了有关failsafe的执行信息，信息全部来自于ExecutionContext对象
 * @author liyibo
 * @date 2026-02-16 12:07
 */
public abstract class ExecutionEvent {
    private final ExecutionContext<?> context;

    ExecutionEvent(ExecutionContext<?> context) {
        this.context = context;
    }

    public Duration getElapsedTime() {
        return context.getElapsedTime();
    }

    public int getAttemptCount() {
        return context.getAttemptCount();
    }

    public int getExecutionCount() {
        return context.getExecutionCount();
    }

    public Optional<Instant> getStartTime() {
        return Optional.ofNullable(context.getStartTime());
    }

    public Duration getElapsedAttemptTime() {
        return context.getElapsedAttemptTime();
    }

    public boolean isFirstAttempt() {
        return context.isFirstAttempt();
    }

    public boolean isRetry() {
        return context.isRetry();
    }
}
