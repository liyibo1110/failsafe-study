package com.github.liyibo1110.failsafe.internal.util;

import com.github.liyibo1110.failsafe.spi.Scheduler;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Delayed;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * 具有双线程池的调度器，刻意把delay和执行，设计成不在同一个线程池来实现（Timer/Worker分离模型）。
 * 延迟后要执行的线程，由FORK_JOIN_POOL或executorService来实际执行
 * @author liyibo
 * @date 2026-02-15 21:41
 */
public final class DelegatingScheduler implements Scheduler {
    public static final DelegatingScheduler INSTANCE = new DelegatingScheduler();
    private static volatile ForkJoinPool FORK_JOIN_POOL;    // 只负责执行任务，不负责delay计时
    private static volatile ScheduledThreadPoolExecutor DELAYER;    // 只负责delay计时
    private final ExecutorService executorService;  // 只负责执行任务，不负责delay计时

    private DelegatingScheduler() {
        this.executorService = null;
    }

    public DelegatingScheduler(ExecutorService executor) {
        this.executorService = executor;
    }


    /**
     * daemon线程工厂
     */
    private static final class DelayerThreadFactory implements ThreadFactory {
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r);
            t.setDaemon(true);
            t.setName("FailsafeDelayScheduler");
            return t;
        }
    }

    /**
     * 自带延迟获取功能的CompletableFuture
     * 即把CompletableFuture伪装成ScheduledFuture来使用，原因是：
     * 1、Executor.submit(r)会返回Future
     * 2、Failsafe的async链需要CompletableFuture
     * 3、Scheduler的schedule方法会返回ScheduledFuture
     * 所以需要一个同时能兼容3个类型的“桥接Future”，那就是这个类了：
     * 1、内部持有Future
     * 2、继承CompletableFuture
     * 3、实现ScheduledFuture
     */
    static final class ScheduledCompletableFuture<V> extends CompletableFuture<V> implements ScheduledFuture<V> {

        /** 实际要存储计算结果的Future */
        volatile Future<V> delegate;

        /** 如果使用ForkJoinPool运行的任务，要临时保存提交任务时的所在的线程 */
        Thread forkJoinPoolThread;

        /** 绝对时间值，代表延迟后要运行的时间点 */
        private final long time;

        ScheduledCompletableFuture(long delay, TimeUnit unit) {
            this.time = System.nanoTime() + unit.toNanos(delay);
        }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(time - System.nanoTime(), TimeUnit.NANOSECONDS);
        }

        /**
         * 通过delay值来比较大小
         */
        @Override
        public int compareTo(Delayed other) {
            if(this == other)
                return 0;
            else if(other instanceof ScheduledCompletableFuture)
                return Long.compare(time, ((ScheduledCompletableFuture<?>) other).time);
            return Long.compare(getDelay(TimeUnit.NANOSECONDS), other.getDelay(TimeUnit.NANOSECONDS));
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            boolean result = super.cancel(mayInterruptIfRunning);
            synchronized(this) {
                if(delegate != null)
                    result = delegate.cancel(mayInterruptIfRunning);
                if(forkJoinPoolThread != null && mayInterruptIfRunning) // ForkJoinTask.cancel是不会自动中断线程的，需要手动处理
                    forkJoinPoolThread.interrupt();
            }
            return result;
        }
    }

    /**
     * 单例get方法（双重加锁版本）
     */
    private static ScheduledExecutorService delayer() {
        if(DELAYER == null) {
            synchronized(DelegatingScheduler.class) {
                if(DELAYER == null) {
                    // 构造特殊的ScheduledThreadPoolExecutor
                    ScheduledThreadPoolExecutor delayer = new ScheduledThreadPoolExecutor(1, new DelayerThreadFactory());
                    delayer.setRemoveOnCancelPolicy(true);
                    DELAYER = delayer;
                }
            }
        }
        return DELAYER;
    }

    /**
     * 单例get方法（双重加锁版本）
     */
    private ExecutorService executorService() {
        if(executorService != null) // 优先使用executorService，否则使用FORK_JOIN_POOL
            return executorService;
        if(FORK_JOIN_POOL == null) {
            synchronized(DelegatingScheduler.class) {
                if(FORK_JOIN_POOL == null) {
                    if(ForkJoinPool.getCommonPoolParallelism() > 1)
                        FORK_JOIN_POOL = ForkJoinPool.commonPool();
                    else
                        FORK_JOIN_POOL = new ForkJoinPool(2);
                }
            }
        }
        return FORK_JOIN_POOL;
    }

    @Override
    public ScheduledFuture<?> schedule(Callable<?> callable, long delay, TimeUnit unit) {
        ScheduledCompletableFuture promise = new ScheduledCompletableFuture(delay, unit);
        ExecutorService service = this.executorService();   // 获取实际执行线程池
        boolean isForkJoinPool = service instanceof ForkJoinPool;

        // 封装要执行的Callable
        Callable<?> completingCallable = () -> {
            try {
                if(isForkJoinPool) {    // 用ForkJoinPool来实际执行
                    synchronized(promise) {
                        promise.forkJoinPoolThread = Thread.currentThread();
                    }
                }
                promise.complete(callable.call());
            } catch (Throwable t) {
                promise.completeExceptionally(t);
            } finally {
                if(isForkJoinPool) {
                    synchronized(promise) {
                        promise.forkJoinPoolThread = null;
                    }
                }
            }
            return null;
        };

        // delay为0，则直接用submit执行即可
        if(delay == 0) {
            promise.delegate = service.submit(completingCallable);
        }else { // 否则使用DELAYER来延迟提交
            promise.delegate = delayer().schedule(() -> {
                synchronized(promise) {
                    if(!promise.isCancelled())
                        promise.delegate = service.submit(completingCallable);
                }
            }, delay, unit);
        }

        return promise;
    }
}
