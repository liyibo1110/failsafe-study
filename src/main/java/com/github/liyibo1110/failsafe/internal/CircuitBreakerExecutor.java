package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreakerOpenException;
import com.github.liyibo1110.failsafe.ExecutionContext;
import com.github.liyibo1110.failsafe.spi.ExecutionResult;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;

/**
 * @author liyibo
 * @date 2026-02-19 15:28
 */
public class CircuitBreakerExecutor<R> extends PolicyExecutor<R> {
    private final CircuitBreakerImpl<R> circuitBreaker;

    public CircuitBreakerExecutor(CircuitBreakerImpl<R> circuitBreaker, int policyIndex) {
        super(circuitBreaker, policyIndex);
        this.circuitBreaker = circuitBreaker;
    }

    @Override
    protected ExecutionResult<R> preExecute() {
        return circuitBreaker.tryAcquirePermit()
                ? null
                : ExecutionResult.exception(new CircuitBreakerOpenException(circuitBreaker));
    }

    @Override
    public void onSuccess(ExecutionResult<R> result) {
        circuitBreaker.recordSuccess();
    }

    @Override
    protected ExecutionResult<R> onFailure(ExecutionContext<R> context, ExecutionResult<R> result) {
        circuitBreaker.recordExecutionFailure(context);
        return result;
    }
}
