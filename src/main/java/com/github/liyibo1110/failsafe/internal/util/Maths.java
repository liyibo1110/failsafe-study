package com.github.liyibo1110.failsafe.internal.util;

/**
 * 数学计算相关工具
 * @author liyibo
 * @date 2026-02-15 18:48
 */
public final class Maths {
    private Maths() {}

    /**
     * 安全加法，如果结果溢出，则返回Long.MAX_VALUE或者Long.MIN_VALUE，
     * 其中(a ^ b) < 0L，意思是判断a和b符号不同（一个正数一个负数），如果是这样则不可能越界
     * 其中(a ^ naiveSum) >= 0L，意思是判断a和计算结果naiveSum符号相同，如果是这样则也不可能越界（如果越界，符号会变）
     * 同时满足以上2个条件，说明计算结果是安全的，否则：Long.MAX_VALUE + (naiveSum >>> 63 ^ 1L)
     * 其中naiveSum >>> 63代表只取naiveSum的符号（0代表整数，1代表负数）
     * 然后再计算^ 1L（异或操作），（0 -> 1, 1 -> 0）
     * 所以(naiveSum >>> 63 ^ 1L)结果是：naiveSum是负数 -> 0，naiveSum是正数 -> 1
     * 最终返回值是Long.MAX_VALUE + (0或1)，正好对应了2种溢出情况：
     * 1、正溢出（两个大数相加），结果返回Long.MAX_VALUE（即饱和到最大值）
     * 2、负溢出（两个大负数相加，溢出变成了正数），结果返回Long.MAX_VALUE + 1 = Long.MIN_VALUE
     */
    public static long add(long a, long b) {
        long naiveSum = a + b;  // 可能溢出，需要检查
        return (a ^ b) < 0L | (a ^ naiveSum) >= 0L ? naiveSum : 9223372036854775807L + (naiveSum >>> 63 ^ 1L);
    }

    /**
     * 将给定的input向下取整到interval的倍数。
     * 例如input=1234，interval=100，结果为（1234 / 100） * 100 = 1200
     * 用于时间窗口对齐、速率限制窗口、统计分桶。
     * 例如timestamp=1690001234567，interval = 1000ms，结果为1690001234000（即对齐到秒级别）
     */
    public static long roundDown(long input, long interval) {
        return (input / interval) * interval;
    }
}
