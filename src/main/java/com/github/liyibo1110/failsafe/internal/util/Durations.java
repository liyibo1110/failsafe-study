package com.github.liyibo1110.failsafe.internal.util;

import java.time.Duration;

/**
 * Duration实例相关工具（防止Duration转换成纳秒时，发生long溢出，即Duration对应的纳秒值过大）
 * @author liyibo
 * @date 2026-02-15 17:04
 */
public final class Durations {
    /** Long类型最大支持的秒数 */
    static long MAX_SECONDS_PER_LONG = Long.MAX_VALUE / 1000_000_000L;
    /** Duration实例的最大值 */
    static Duration MAX_SAFE_NANOS_DURATION = Duration.ofSeconds(MAX_SECONDS_PER_LONG);

    private Durations() {}

    /**
     * 将给定的Duration转换成安装的Duration，防止转换纳秒时发生long溢出
     */
    public static Duration ofSafeNanos(Duration d) {
        return d.getSeconds() < MAX_SECONDS_PER_LONG ? d : MAX_SAFE_NANOS_DURATION;
    }
}
