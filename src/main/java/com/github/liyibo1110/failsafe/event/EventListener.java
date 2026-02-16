package com.github.liyibo1110.failsafe.event;

/**
 * 事件监听器（即event消费者）
 * @author liyibo
 * @date 2026-02-16 12:04
 */
@FunctionalInterface
public interface EventListener<E> {
    void accept(E event) throws Throwable;

    /**
     * 执行accept并且吞所有异常
     */
    default void acceptUnchecked(E event) {
        try {
            this.accept(event);
        } catch (Throwable ignore) {
            // nothing to do
        }
    }
}
