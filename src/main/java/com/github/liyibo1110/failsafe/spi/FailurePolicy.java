package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.FailurePolicyConfig;
import com.github.liyibo1110.failsafe.Policy;

/**
 * 专门用于处理运行失败的policy
 * @author liyibo
 * @date 2026-02-17 18:55
 */
public interface FailurePolicy<R> extends Policy<R> {

    FailurePolicyConfig<R> getConfig();

    /**
     * 根据给定的result和异常，判断是否失败（默认就是利用FailurePolicyConfig的CheckedBiPredicate<R, Throwable>）
     */
    default boolean isFailure(R result, Throwable t) {
        FailurePolicyConfig<R> config = this.getConfig();
        // 如果异常条件集合为空，则但凡有异常即为失败
        if(config.getFailureConditions().isEmpty())
            return t != null;

        for(var predicate : config.getFailureConditions()) {
            try {
                if(predicate.test(result, t))   // 命中了就算失败
                    return true;
            } catch (Throwable ignore) {

            }
        }

        // 上面都没有命中，则失败规则为：异常存在，同时exceptionsChecked开关为false
        return t != null && !config.isExceptionsChecked();
    }
}
