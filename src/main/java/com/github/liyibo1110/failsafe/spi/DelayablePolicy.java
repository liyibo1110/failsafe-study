package com.github.liyibo1110.failsafe.spi;

import com.github.liyibo1110.failsafe.DelayablePolicyConfig;
import com.github.liyibo1110.failsafe.ExecutionContext;
import com.github.liyibo1110.failsafe.Policy;
import com.github.liyibo1110.failsafe.internal.util.Durations;

import java.time.Duration;

/**
 * 可以在2个execution之间delay的policy
 * @author liyibo
 * @date 2026-02-18 11:59
 */
public interface DelayablePolicy<R> extends Policy<R> {
    DelayablePolicyConfig<R> getConfig();

    /**
     * 计算delay值，如果未配置延迟函数或计算出的delay无效，则返回null
     */
    default Duration computeDelay(ExecutionContext<R> context) {
        DelayablePolicyConfig<R> config = getConfig();
        Duration computed = null;
        // 延迟条件1：要配置delayFn
        if(context != null && config.getDelayFn() != null) {
            R result = context.getLastResult();
            Throwable exception = context.getLastException();

            R delayResult = config.getDelayResult();
            Class<? extends Throwable> delayFailure = config.getDelayException();
            // 延迟条件2：result和delayResult要匹配
            boolean delayResultMatched = delayResult == null || delayResult.equals(result);
            // 延迟条件3：如果配置了delayException，则要和result的exception类型匹配
            boolean delayExceptionMatched  = delayFailure == null || (exception != null && delayFailure.isAssignableFrom(exception.getClass()));
            if(delayResultMatched && delayExceptionMatched) {   // 都满足了就会计算delay时间
                try {
                    computed = Durations.ofSafeNanos(config.getDelayFn().get(context));
                } catch (Throwable t) {
                    if(t instanceof RuntimeException)
                        throw (RuntimeException)t;
                    else
                        throw new RuntimeException(t);
                }
            }
        }

        return computed != null && !computed.isNegative() ? computed : null;
    }
}
