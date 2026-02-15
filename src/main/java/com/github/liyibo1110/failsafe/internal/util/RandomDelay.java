package com.github.liyibo1110.failsafe.internal.util;

/**
 * 生成随机delay时间的工具类
 * @author liyibo
 * @date 2026-02-15 17:20
 */
public final class RandomDelay {
    private RandomDelay() {}

    /**
     * 生成范围内的随机值（用了区间映射公式），random为[0, 1)
     * 例如min=100，max=300，range则为300-100=200
     * random=0.0，delay=100
     * random=0.5，delay=100 + 200*0.5 = 200
     * random=0.9，delay=100 + 200*0.9 = 280
     * 用于随机backoff区间、随机限速窗口
     */
    public static long randomDelayInRange(long delayMin, long delayMax, double random) {
        return (long)(random * (delayMax - delayMin)) + delayMin;
    }

    /**
     * 根据delay初始值，以及抖动系数和随机因子，生成最终的delay值
     * 第一行(1 - random * 2)的意义是：将random[0, 1)，变成random[-1, 1]，
     * 再乘以jitter，变成random[-jitter, +jitter]
     * 第二行就是delay增或减[-jitter, +jitter]
     * 例如delay=1000ms，jitter=200ms，最终区间是[800, 1200]
     * 用于固定延迟 + 抖动，防止多节点同时重试导致雪崩
     */
    public static long randomDelay(long delay, long jitter, double random) {
        // 随机加减的delay（相当于delta值，可以为正或负）
        double randomAddend = (1 - random * 2) * jitter;
        return (long)(delay + randomAddend);
    }

    /**
     * 根据delay初始值，以及抖动系数和随机因子，生成最终的delay值
     * 这个和上面的方法差不太多，但是是按“比例抖动”，而不是"按值抖动"
     * 第一行是一样的逻辑，最后再加个1，变成random[1 - jitterFactor, 1 + jitterFactor]
     * 第二行就是delay乘以[1 - jitterFactor, 1 + jitterFactor]
     * 例如delay=1000ms，jitterFactor=0.3，jitterFactor最终区间是[0.7, 1.3]，最终区间是[700, 1300]
     * 用于指数级别变化的backoff
     */
    public static long randomDelay(long delay, double jitterFactor, double random) {
        double randomFactor = 1 + (1 - random * 2) * jitterFactor;
        return (long)(delay * randomFactor);
    }
}
