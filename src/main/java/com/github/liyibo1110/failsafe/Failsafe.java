package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.internal.util.Assert;
import com.github.liyibo1110.failsafe.internal.util.Lists;

import java.util.Collections;
import java.util.List;

/**
 * 客户端主API入口
 * @author liyibo
 * @date 2026-02-16 01:11
 */
public class Failsafe {

    /**
     * 增加Policy对应功能，outerPolicy会放到policies之前
     * @param <R> 结果类型
     * @param <P> Policy的类型
     */
    @SafeVarargs
    public static <R, P extends Policy<R>> FailsafeExecutor<R> with(P outerPolicy, P... policies) {
        Assert.notNull(outerPolicy, "outerPolicy");
        return new FailsafeExecutor<>(Lists.of(outerPolicy, policies));
    }

    public static <R> FailsafeExecutor<R> with(List<? extends Policy<R>> policies) {
        Assert.notNull(policies, "policies");
        Assert.isTrue(!policies.isEmpty(), "At least one policy must be supplied");
        return new FailsafeExecutor<>(policies);
    }

    /**
     * 返回空集合版本的FailsafeExecutor
     */
    public static <R> FailsafeExecutor<R> none() {
        return new FailsafeExecutor<>(Collections.emptyList());
    }
}
