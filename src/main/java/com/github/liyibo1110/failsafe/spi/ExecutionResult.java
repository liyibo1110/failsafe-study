package com.github.liyibo1110.failsafe.spi;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * 用来表示在policy处理之前或之后，对0个或多个policy执行尝试的内部结果。
 * 如果policy已完成处理结果，或不再能够处理（例如超出retry次数），则因将ExecutionResult标记为完成
 * 此类不可变。
 * @author liyibo
 * @date 2026-02-16 22:59
 */
public final class ExecutionResult<R> {
    /** null值的CompletableFuture */
    private static final CompletableFuture<?> NULL_FUTURE = CompletableFuture.completedFuture(null);

    /** 没有实际值的ExecutionResult实例 */
    private static final ExecutionResult<?> NONE = new ExecutionResult<>(null, null, true, 0, true, true, true);

    /** 执行结果 */
    private final R result;

    /** 执行异常 */
    private final Throwable exception;

    /** 是否没有正式的结果 */
    private final boolean nonResult;

    /** 根据policy，下一次执行前应该等待的时间 */
    private final long delayNanos;

    /** 一个policy是否已处理完成 */
    private final boolean complete;

    /** 一个policy是否已成功处理 */
    private final boolean success;

    /** 所有的policy是否已成功处理 */
    private final Boolean successAll;

    public ExecutionResult(R result, Throwable exception) {
        this(result, exception, false, 0, true, exception == null, exception == null);
    }

    private ExecutionResult(R result, Throwable exception, boolean nonResult, long delayNanos, boolean complete,
                            boolean success, Boolean successAll) {
        this.nonResult = nonResult;
        this.result = result;
        this.exception = exception;
        this.delayNanos = delayNanos;
        this.complete = complete;
        this.success = success;
        this.successAll = successAll;
    }

    /**
     * 返回null值的CompletableFuture<ExecutionResult<R>>
     */
    public static <R> CompletableFuture<ExecutionResult<R>> nullFuture() {
        return (CompletableFuture<ExecutionResult<R>>)NULL_FUTURE;
    }

    /**
     * 将给定的执行结果，封装成对应的ExecutionResult实例
     */
    public static <R> ExecutionResult<R> success(R result) {
        return new ExecutionResult<>(result, null, false, 0, true, true, true);
    }

    /**
     * 将给定的异常，封装成对应的ExecutionResult实例
     */
    public static <R> ExecutionResult<R> exception(Throwable exception) {
        return new ExecutionResult<>(null, exception, false, 0, true, false, false);
    }

    public static <R> ExecutionResult<R> none() {
        return (ExecutionResult<R>)NONE;
    }

    public R getResult() {
        return result;
    }

    public Throwable getException() {
        return exception;
    }

    public long getDelay() {
        return delayNanos;
    }

    public boolean isComplete() {
        return complete;
    }

    public boolean isNonResult() {
        return nonResult;
    }

    public boolean isSuccess() {
        return success;
    }


    public boolean getSuccessAll() {
        return successAll != null && successAll;
    }

    /* 以下各种withXXX方法，其实就是要修改一些字段的值，因为ExecutionResult是不可变，因此都会判断是直接返回自身（没必要改）还是new个新实例 */

    /**
     * 返回无结果的ExecutionResult，且complete和success为true
     */
    public ExecutionResult<R> withNonResult() {
        return success && this.result == null && nonResult
                ? this
                : new ExecutionResult<>(null, null, true, delayNanos, true, true, successAll);
    }

    public ExecutionResult<R> withResult(R result) {
        // result和新result全为null，相当于没有变化
        boolean unchangedNull = this.result == null && result == null && this.exception == null;
        // result旧值和新值相等，相当于也没有变化
        boolean unchangedNotNull = this.result != null && this.result.equals(result);
        return this.success && (unchangedNull || unchangedNotNull)
                ? this
                : new ExecutionResult<>(result, null, nonResult, delayNanos, true, true, successAll);
    }

    /**
     * complete尝试改为false
     */
    public ExecutionResult<R> withNotComplete() {
        return !this.complete
                ? this
                : new ExecutionResult<>(result, exception, nonResult, delayNanos, false, success, successAll);
    }

    /**
     * success的改成失败
     */
    public ExecutionResult<R> withException() {
        return !this.success
                ? this
                : new ExecutionResult<>(result, exception, nonResult, delayNanos, complete, false, false);
    }

    public ExecutionResult<R> withSuccess() {
        return this.complete && this.success
                ? this
                : new ExecutionResult<>(result, exception, nonResult, delayNanos, true, true, successAll);
    }

    public ExecutionResult<R> withDelay(long delayNanos) {
        return this.delayNanos == delayNanos
                ? this
                : new ExecutionResult<>(result, exception, nonResult, delayNanos, complete, success, successAll);
    }

    public ExecutionResult<R> with(long delayNanos, boolean complete, boolean success) {
        return this.delayNanos == delayNanos && this.complete == complete && this.success == success
                ? this
                : new ExecutionResult<>(result, exception, nonResult, delayNanos, complete, success,
                successAll == null ? success : success && successAll);
    }

    @Override
    public String toString() {
        return "[" + "result=" + result + ", exception=" + exception + ", nonResult=" + nonResult + ", delayNanos="
                + delayNanos + ", complete=" + complete + ", success=" + success + ", successAll=" + successAll + ']';
    }

    @Override
    public boolean equals(Object obj) {
        if(this == obj)
            return true;
        if(obj == null || getClass() != obj.getClass())
            return false;
        ExecutionResult<?> that = (ExecutionResult<?>)obj;
        return Objects.equals(result, that.result) && Objects.equals(exception, that.exception);
    }

    @Override
    public int hashCode() {
        return Objects.hash(result, exception);
    }
}
