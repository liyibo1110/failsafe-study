package com.github.liyibo1110.failsafe;

/**
 * @author liyibo
 * @date 2026-02-19 14:52
 */
public class CircuitBreakerOpenException extends FailsafeException {
    private static final long serialVersionUID = 1L;

    private final CircuitBreaker<?> circuitBreaker;

    public CircuitBreakerOpenException(CircuitBreaker<?> circuitBreaker) {
        this.circuitBreaker = circuitBreaker;
    }

    public CircuitBreaker<?> getCircuitBreaker() {
        return circuitBreaker;
    }
}
