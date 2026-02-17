package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.ExecutionContext;
import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionAttemptedEvent;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;
import com.github.liyibo1110.failsafe.event.ExecutionScheduledEvent;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;

import java.time.Duration;

/**
 * event处理器（消费）
 * @author liyibo
 * @date 2026-02-17 10:42
 */
public interface EventHandler<R> {

    void handle(ExecutionResult<R> result, ExecutionContext<R> context);

    /**
     * 根据给定的EventListener，生成处理ExecutionCompletedEvent的EventHandler实例
     * 重点是真正的消费逻辑，是在EventListener中实现的
     */
    static <R> EventHandler<R> ofExecutionCompleted(EventListener<ExecutionCompletedEvent<R>> handler) {
        return handler == null ? null : (result, context) -> {
          handler.acceptUnchecked(new ExecutionCompletedEvent<>(result.getResult(), result.getException(), context));
        };
    }

    /**
     * 根据给定的EventListener，生成处理ExecutionAttemptedEvent的EventHandler实例
     * 重点是真正的消费逻辑，是在EventListener中实现的
     */
    static <R> EventHandler<R> ofExecutionAttempted(EventListener<ExecutionAttemptedEvent<R>> handler) {
        return handler == null ? null : (result, context) -> {
            handler.acceptUnchecked(new ExecutionAttemptedEvent<>(result.getResult(), result.getException(), context));
        };
    }

    /**
     * 根据给定的EventListener，生成处理ExecutionScheduledEvent的EventHandler实例
     * 重点是真正的消费逻辑，是在EventListener中实现的
     */
    static <R> EventHandler<R> ofExecutionScheduled(EventListener<ExecutionScheduledEvent<R>> handler) {
        return handler == null ? null : (result, context) -> {
            handler.acceptUnchecked(new ExecutionScheduledEvent<>(result.getResult(), result.getException(),
                    Duration.ofNanos(result.getDelay()), context));
        };
    }
}
