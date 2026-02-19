package com.github.liyibo1110.failsafe.internal;

import com.github.liyibo1110.failsafe.CircuitBreaker;
import com.github.liyibo1110.failsafe.CircuitBreakerConfig;
import com.github.liyibo1110.failsafe.ExecutionContext;
import com.github.liyibo1110.failsafe.event.CircuitBreakerStateChangedEvent;
import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.spi.DelayablePolicy;
import com.github.liyibo1110.failsafe.spi.FailurePolicy;
import com.github.liyibo1110.failsafe.spi.PolicyExecutor;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author liyibo
 * @date 2026-02-19 14:59
 */
public class CircuitBreakerImpl<R> implements CircuitBreaker<R>, FailurePolicy<R>, DelayablePolicy<R> {
    private final CircuitBreakerConfig<R> config;

    protected final AtomicReference<CircuitState<R>> state = new AtomicReference<>();

    public CircuitBreakerImpl(CircuitBreakerConfig<R> config) {
        this.config = config;
        state.set(new ClosedState<>(this));
    }

    @Override
    public CircuitBreakerConfig<R> getConfig() {
        return config;
    }

    @Override
    public boolean tryAcquirePermit() {
        return state.get().tryAcquirePermit();
    }

    @Override
    public void close() {
        transitionTo(State.CLOSED, config.getCloseListener(), null);
    }

    @Override
    public State getState() {
        return state.get().getState();
    }

    @Override
    public int getExecutionCount() {
        return state.get().getStats().getExecutionCount();
    }

    @Override
    public Duration getRemainingDelay() {
        return state.get().getRemainingDelay();
    }

    @Override
    public long getFailureCount() {
        return state.get().getStats().getFailureCount();
    }

    @Override
    public int getFailureRate() {
        return state.get().getStats().getFailureRate();
    }

    @Override
    public int getSuccessCount() {
        return state.get().getStats().getSuccessCount();
    }

    @Override
    public int getSuccessRate() {
        return state.get().getStats().getSuccessRate();
    }

    @Override
    public void halfOpen() {
        transitionTo(State.HALF_OPEN, config.getHalfOpenListener(), null);
    }

    @Override
    public boolean isClosed() {
        return State.CLOSED.equals(getState());
    }

    @Override
    public boolean isHalfOpen() {
        return State.HALF_OPEN.equals(getState());
    }

    @Override
    public boolean isOpen() {
        return State.OPEN.equals(getState());
    }

    @Override
    public void open() {
        transitionTo(State.OPEN, config.getOpenListener(), null);
    }

    @Override
    public void recordFailure() {
        recordExecutionFailure(null);
    }

    @Override
    public void recordException(Throwable exception) {
        recordResult(null, exception);
    }

    @Override
    public void recordResult(R result) {
        recordResult(result, null);
    }

    @Override
    public void recordSuccess() {
        state.get().recordSuccess();
    }

    @Override
    public String toString() {
        return getState().toString();
    }

    protected void recordResult(R result, Throwable exception) {
        if(isFailure(result, exception))
            state.get().recordFailure(null);
        else
            state.get().recordSuccess();
    }

    protected void transitionTo(State newState, EventListener<CircuitBreakerStateChangedEvent> listener,
                                ExecutionContext<R> context) {
        boolean transitioned = false;
        State currentState;

        synchronized (this) {
            currentState = getState();
            if(!getState().equals(newState)) {
                switch(newState) {
                    case CLOSED:
                        state.set(new ClosedState<>(this));
                        break;
                    case OPEN:
                        Duration computedDelay = computeDelay(context);
                        state.set(new OpenState<>(this, state.get(), computedDelay != null ? computedDelay : config.getDelay()));
                        break;
                    case HALF_OPEN:
                        state.set(new HalfOpenState<>(this));
                        break;
                }
                transitioned = true;
            }
        }

        if(transitioned && listener != null) {
            try {
                listener.accept(new CircuitBreakerStateChangedEvent(currentState));
            } catch (Throwable ignore) {
                // nothing to do
            }
        }
    }

    protected void recordExecutionFailure(ExecutionContext<R> context) {
        state.get().recordFailure(context);
    }

    protected void open(ExecutionContext<R> context) {
        transitionTo(State.OPEN, config.getOpenListener(), context);
    }

    @Override
    public PolicyExecutor<R> toExecutor(int policyIndex) {
        return new CircuitBreakerExecutor<>(this, policyIndex);
    }
}
