package com.github.liyibo1110.failsafe.internal.util;

/**
 * Assertion相关工具
 * @author liyibo
 * @date 2026-02-15 16:59
 */
public final class Assert {
    private Assert() {}

    /**
     * 给定的表达式必须要为true，否则抛出IllegalArgumentException
     */
    public static void isTrue(boolean expression, String errorMessageFormat, Object... args) {
        if(!expression)
            throw new IllegalArgumentException(String.format(errorMessageFormat, args));
    }

    /**
     * 给定的reference不能为null，否则抛出NullPointerException，不为null则返回自身
     */
    public static <T> T notNull(T reference, String parameterName) {
        if(reference == null)
            throw new NullPointerException(parameterName + " cannot be null.");
        return reference;
    }

    /**
     * 和isTrue是完全一样的逻辑，只是会抛出IllegalStateException异常
     */
    public static void state(boolean expression, String errorMessageFormat, Object... args) {
        if(!expression)
            throw new IllegalStateException(String.format(errorMessageFormat, args));
    }
}
