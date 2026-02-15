package com.github.liyibo1110.failsafe.internal.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * List集合相关工具
 * @author liyibo
 * @date 2026-02-15 19:15
 */
public final class Lists {
    private Lists() {}

    /**
     * 将给定的元素，和数组元素，整合成List
     */
    public static <T> List<T> of(T first, T[] rest) {
        List<T> result = new ArrayList<>(rest.length + 1);
        result.add(first);
        Collections.addAll(result, rest);
        return result;
    }
}
