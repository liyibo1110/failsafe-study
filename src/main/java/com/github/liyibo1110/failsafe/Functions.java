package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.AsyncRunnable;
import com.github.liyibo1110.failsafe.function.CheckedConsumer;
import com.github.liyibo1110.failsafe.function.CheckedFunction;
import com.github.liyibo1110.failsafe.function.CheckedRunnable;
import com.github.liyibo1110.failsafe.function.CheckedSupplier;
import com.github.liyibo1110.failsafe.function.ContextualRunnable;
import com.github.liyibo1110.failsafe.function.ContextualSupplier;
import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.spi.AsyncExecutionInternal;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.FailsafeFuture;
import com.github.liyibo1110.failsafe.spi.Scheduler;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/**
 * 用于创建（装饰）failsafe运行函数
 * @author liyibo
 * @date 2026-02-16 13:27
 */
final class Functions {

    /**
     * ContextualSupplier<R, R> -> Function<SyncExecutionImpl<R>, ExecutionResult<R>>
     * 内部会先执行preExecute，然后调用传入的supplier，记录结果并返回，还会处理线程中断
     */
    static <R> Function<SyncExecutionImpl<R>, ExecutionResult<R>> get(ContextualSupplier<R, R> supplier, Executor executor) {
        return execution -> {
            ExecutionResult<R> result;
            Throwable throwable = null;
            try {
                execution.preExecute(); // 触发preExecute()
                result = ExecutionResult.success(withExecutor(supplier, executor).get(execution)); // 正式调用supplier
            } catch (Throwable t) {
                throwable = t;
                result = ExecutionResult.exception(t);
            }
            execution.record(result);

            synchronized(execution.getLock()) {
                execution.setInterruptable(false);
                if(execution.isInterrupted()) {
                    Thread.interrupted();
                    return execution.getResult();
                }else if(throwable instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
            }

            return result;
        };
    }

    /**
     * ContextualSupplier<R, R> -> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>>
     */
    static <R> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> getPromise(
            ContextualSupplier<R, R> supplier, Executor executor) {
        Assert.notNull(supplier, "supplier");
        return execution -> {
            ExecutionResult<R> result;
            try {
                execution.preExecute();
                result = ExecutionResult.success(withExecutor(supplier, executor).get(execution));
            } catch (Throwable t) {
                result = ExecutionResult.exception(t);
            }
            execution.record(result);
            // 异步版本不用像上面get那样麻烦了，直接放入CompletableFuture即可
            return CompletableFuture.completedFuture(result);
        };
    }

    /**
     * AsyncRunnable<R> -> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>>
     * 因为这次参数是Runnable，所以无论执行正常与否都没有任何返回值，所以失败了只记录即可。
     */
    static <R> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> getPromiseExecution(
            AsyncRunnable<R> runnable, Executor executor) {
        Assert.notNull(runnable, "runnable");
        return new Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>>() {
            @Override
            public synchronized CompletableFuture<ExecutionResult<R>> apply(AsyncExecutionInternal<R> execution) {
                try {
                    execution.preExecute();
                    withExecutor(runnable, executor).run(execution);
                } catch (Throwable t) {
                    execution.record(null, t);
                }
                return ExecutionResult.nullFuture();
            }
        };
    }

    /**
     * ContextualSupplier<R, ? extends CompletionStage<? extends R>> -> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>>
     */
    static <R> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> getPromiseOfStage(
            ContextualSupplier<R, ? extends CompletionStage<? extends R>> supplier, FailsafeFuture<R> future,
            Executor executor) {
        Assert.notNull(supplier, "supplier");
        return execution -> {
            CompletableFuture<ExecutionResult<R>> promise = new CompletableFuture<>();
            try {
                execution.preExecute();
                CompletionStage<? extends R> stage = withExecutor(supplier, executor).get(execution);

                if(stage == null) {
                    ExecutionResult<R> r = ExecutionResult.success(null);
                    execution.record(r);
                    promise.complete(r);
                }else {
                    if(stage instanceof Future)
                      future.propagateCancellation((Future<R>)stage);
                    stage.whenComplete((result, exception) -> {
                        if(exception instanceof CompletionException)
                            exception = exception.getCause();
                        ExecutionResult<R> r = exception == null ? ExecutionResult.success(result) : ExecutionResult.exception(exception);
                        execution.record(r);
                        promise.complete(r);
                    });
                }
            } catch (Throwable t) {
                ExecutionResult<R> result = ExecutionResult.exception(t);
                execution.record(result);
                promise.complete(result);
            }
            return promise;
        };
    }

    /**
     * Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> -> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>>
     * 给定的function如果之前记录了执行结果，则返回结果，否则返回innerFn
     */
    static <R> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> toExecutionAware(
            Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> innerFn) {
        return execution -> {
            ExecutionResult<R> result = execution.getResult();
            if(result == null)
                return innerFn.apply(execution);
            else
                return CompletableFuture.completedFuture(result);
        };
    }

    /**
     * Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> -> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>>
     * 新函数在首次调用时，会异步地应用innerFn，在后续调用时会同步地调用，并返回一个包含结果的promise
     */
    static <R> Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> toAsync(
            Function<AsyncExecutionInternal<R>, CompletableFuture<ExecutionResult<R>>> innerFn, Scheduler scheduler,
            FailsafeFuture<R> future) {
        AtomicBoolean scheduled = new AtomicBoolean();  // 之前是否已经执行过了（执行过scheduled值会为true）
        return execution -> {
            if(scheduled.get()) {   // 如果之前执行过，直接同步调用innerFn
                return innerFn.apply(execution);
            }else { // 首次执行，会异步调用innerFn
                CompletableFuture<ExecutionResult<R>> promise = new CompletableFuture<>();
                Callable<Object> callable = () -> innerFn.apply(execution).whenComplete((result, error) -> {
                    if(error == null)
                        promise.complete(result);
                    else
                        promise.completeExceptionally(error);
                });

                try {
                    scheduled.set(true); // 标记为调用了，这里其实没有开始调用，下一步才是调用
                    Future<?> scheduledFuture = scheduler.schedule(callable, 0, TimeUnit.NANOSECONDS);

                    future.setCancelFn(-1, (mayInterrupt, cancelResult) -> {
                        scheduledFuture.cancel(mayInterrupt);

                        if(!execution.isPreExecuted())
                            promise.complete(cancelResult);
                    });
                } catch (Throwable t) {
                    promise.completeExceptionally(t);
                }
                return promise;
            }
        };
    }

    /**
     * 将CheckedRunnable装饰成ContextualSupplier<Void, Void>（只执行，然后返回null）
     */
    static ContextualSupplier<Void, Void> toCtxSupplier(CheckedRunnable runnable) {
        Assert.notNull(runnable, "runnable");
        return ctx -> {
            runnable.run();
            return null;
        };
    }

    /**
     * 将ContextualRunnable<Void>装饰成ContextualSupplier<Void, Void>（只执行，然后返回null）
     */
    static ContextualSupplier<Void, Void> toCtxSupplier(ContextualRunnable<Void> runnable) {
        Assert.notNull(runnable, "runnable");
        return ctx -> {
            runnable.run(ctx);
            return null;
        };
    }

    /**
     * 将CheckedSupplier<T>装饰成ContextualSupplier<R, T>（执行然后正常返回值）
     */
    static <R, T> ContextualSupplier<R, T> toCtxSupplier(CheckedSupplier<T> supplier) {
        Assert.notNull(supplier, "supplier");
        return ctx -> supplier.get();
    }

    /**
     * 将ContextualSupplier<R, T>装饰成同类型，但是内部使用了指定的Executor来异步执行get方法
     */
    static <R, T> ContextualSupplier<R, T> withExecutor(ContextualSupplier<R, T> supplier, Executor executor) {
        return executor == null ? supplier : ctx -> {
            executor.execute(() -> {
                try {
                    supplier.get(ctx);
                } catch (Throwable t) {
                    handleExecutorThrowable(t);
                }
            });
            return null;
        };
    }

    /**
     * 将AsyncRunnable<R>装饰成AsyncRunnable<R>，但是内部使用了指定的Executor来异步执行run方法
     */
    static <R> AsyncRunnable<R> withExecutor(AsyncRunnable<R> runnable, Executor executor) {
        return executor == null ? runnable : exec -> {
            executor.execute(() -> {
                try {
                    runnable.run(exec);
                } catch (Throwable t) {
                    handleExecutorThrowable(t);
                }
            });
        };
    }

    /**
     * 处理执行器产生的异常，如果是RuntimeException和Error则直接抛出，否则统一封装成FailsafeException
     */
    private static void handleExecutorThrowable(Throwable t) {
        if(t instanceof RuntimeException)
            throw (RuntimeException)t;
        if(t instanceof Error)
            throw (Error)t;
        throw new FailsafeException(t);
    }

    /**
     * 将CheckedConsumer<T>装饰成CheckedFunction<T, R>（执行然后返回null）
     */
    static <T, R> CheckedFunction<T, R> toFn(CheckedConsumer<T> consumer) {
        return t -> {
            consumer.accept(t);
            return null;
        };
    }

    /**
     * 将CheckedRunnable装饰成CheckedFunction<T, R>（执行然后返回null）
     */
    static <T, R> CheckedFunction<T, R> toFn(CheckedRunnable runnable) {
        return t -> {
            runnable.run();
            return null;
        };
    }

    /**
     * 将CheckedSupplier<? extends R>装饰成CheckedFunction<T, R>（无参数执行然后正常返回）
     */
    static <T, R> CheckedFunction<T, R> toFn(CheckedSupplier<? extends R> supplier) {
        return t -> supplier.get();
    }

    /**
     * 将对象装饰成CheckedFunction<T, R>（即直接返回对象本身）
     */
    static <T, R> CheckedFunction<T, R> toFn(R result) {
        return t -> result;
    }
}
