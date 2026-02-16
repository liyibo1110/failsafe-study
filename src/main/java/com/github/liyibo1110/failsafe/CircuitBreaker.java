package com.github.liyibo1110.failsafe;

/**
 * 断路器
 * @author liyibo
 * @date 2026-02-16 12:20
 */
public interface CircuitBreaker<R> extends Policy<R> {
    /**
     * 断路器状态，只有基础的3种，比resilience4j要少很多
     */
    enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }
}
