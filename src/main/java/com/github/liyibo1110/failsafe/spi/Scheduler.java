package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.internal.util.DelegatingScheduler;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * 调度执行器
 * @author liyibo
 * @date 2026-02-15 19:44
 */
public interface Scheduler {
    Scheduler DEFAULT = DelegatingScheduler.INSTANCE;

    /**
     * 指定特定时间后，开始执行Callable
     */
    ScheduledFuture<?> schedule(Callable<?> callable, long delay, TimeUnit unit);

    /**
     * 适配ScheduledExecutorService的schedule方法
     */
    static Scheduler of(ScheduledExecutorService service) {
        return service::schedule;
    }

    /**
     * 适配DelegatingScheduler的schedule方法
     */
    static Scheduler of(ExecutorService service) {
        return service instanceof ScheduledExecutorService
                ? of((ScheduledExecutorService)service)
                : new DelegatingScheduler(service); // 返回DelegatingScheduler包装类（包装了ExecutorService）
    }
}
