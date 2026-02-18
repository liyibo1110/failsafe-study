package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.CheckedBiPredicate;
import com.github.liyibo1110.failsafe.function.CheckedPredicate;
import com.github.liyibo1110.failsafe.internal.util.Assert;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 用来构建FailurePolicyConfig的字段
 * @author liyibo
 * @date 2026-02-18 19:24
 */
public abstract class FailurePolicyBuilder<S, C extends FailurePolicyConfig<R>, R> extends PolicyBuilder<S, C, R>  {
    protected FailurePolicyBuilder(C config) {
        super(config);
    }

    /**
     * 增加failure对应的exception
     */
    public S handle(Class<? extends Throwable> exception) {
        Assert.notNull(exception, "exception");
        return this.handle(Arrays.asList(exception));
    }

    public S handle(Class<? extends Throwable>... exceptions) {
        Assert.notNull(exceptions, "exceptions");
        Assert.isTrue(exceptions.length > 0, "exceptions cannot be empty");
        return this.handle(Arrays.asList(exceptions));
    }

    public S handle(List<Class<? extends Throwable>> exceptions) {
        Assert.notNull(exceptions, "exceptions");
        Assert.isTrue(!exceptions.isEmpty(), "exceptions cannot be empty");
        config.exceptionsChecked = true;
        config.failureConditions.add(failurePredicateFor(exceptions));
        return (S)this;
    }

    public S handleIf(CheckedPredicate<? extends Throwable> failurePredicate) {
        Assert.notNull(failurePredicate, "failurePredicate");
        config.exceptionsChecked = true;
        config.failureConditions.add(failurePredicateFor(failurePredicate));
        return (S)this;
    }

    public S handleIf(CheckedBiPredicate<R, ? extends Throwable> resultPredicate) {
        Assert.notNull(resultPredicate, "resultPredicate");
        config.exceptionsChecked = true;
        config.failureConditions.add((CheckedBiPredicate<R, Throwable>)resultPredicate);
        return (S)this;
    }

    public S handleResult(R result) {
        config.failureConditions.add(resultPredicateFor(result));
        return (S)this;
    }

    public S handleResultIf(CheckedPredicate<R> resultPredicate) {
        Assert.notNull(resultPredicate, "resultPredicate");
        config.failureConditions.add(resultPredicateFor(resultPredicate));
        return (S)this;
    }

    /**
     * R -> CheckedBiPredicate（传入的结果和参数相等，则返回true）
     */
    static <R> CheckedBiPredicate<R, Throwable> resultPredicateFor(R result) {
        return (t, u) -> result == null ? t == null && u == null : Objects.equals(result, t);
    }

    /**
     * CheckedPredicate -> CheckedBiPredicate
     */
    static <R> CheckedBiPredicate<R, Throwable> failurePredicateFor(CheckedPredicate<? extends Throwable> failurePredicate) {
        return (t, u) -> u != null && ((CheckedPredicate<Throwable>)failurePredicate).test(u);
    }

    static <R> CheckedBiPredicate<R, Throwable> resultPredicateFor(CheckedPredicate<R> resultPredicate) {
        return (t, u) -> {
            if(u == null)
                return resultPredicate.test(t);
            else
                return false;
        };
    }

    /**
     * ThrowableList -> CheckedBiPredicate
     */
    static <R> CheckedBiPredicate<R, Throwable> failurePredicateFor(List<Class<? extends Throwable>> failures)  {
        return (t, u) -> {
            if(u == null)   // 没有exception则返回false
                return false;
            for(Class<? extends Throwable> failureType : failures) {
                if(failureType.isAssignableFrom(u.getClass()))
                    return true;
            }
            return false;
        };
    }
}
