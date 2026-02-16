package com.github.liyibo1110.failsafe.event;

import com.github.liyibo1110.failsafe.CircuitBreaker;

/**
 * 断路器状态切换事件
 * @author liyibo
 * @date 2026-02-16 12:25
 */
public class CircuitBreakerStateChangedEvent {
    private final CircuitBreaker.State previousState;

    public CircuitBreakerStateChangedEvent(CircuitBreaker.State previousState) {
        this.previousState = previousState;
    }

    public CircuitBreaker.State getPreviousState() {
        return previousState;
    }
}
