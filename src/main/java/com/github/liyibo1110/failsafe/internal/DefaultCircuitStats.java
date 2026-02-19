package com.github.liyibo1110.failsafe.internal;

/**
 * CircuitStats的默认实现，用于追踪单个执行结果（即只用一个result来记录所有）
 * @author liyibo
 * @date 2026-02-19 15:05
 */
class DefaultCircuitStats implements CircuitStats {
    /** -1为初始值，0为失败、1为成功 */
    volatile int result = -1;

    @Override
    public int getFailureCount() {
        return result == 0 ? 1 : 0;
    }

    @Override
    public int getExecutionCount() {
        return result == -1 ? 0 : 1;
    }

    @Override
    public int getSuccessCount() {
        return result == 1 ? 1 : 0;
    }

    @Override
    public int getFailureRate() {
        return getFailureCount() * 100;
    }

    @Override
    public int getSuccessRate() {
        return getSuccessCount() * 100;
    }

    @Override
    public void recordFailure() {
        result = 0;
    }

    @Override
    public void recordSuccess() {
        result = 1;
    }

    @Override
    public void reset() {
        result = -1;
    }
}
