package com.github.liyibo1110.failsafe;

/**
 * @author liyibo
 * @date 2026-02-17 16:43
 */
class CallImpl<R> implements Call<R> {
    private volatile SyncExecutionImpl<R> execution;

    void setExecution(SyncExecutionImpl<R> execution) {
        this.execution = execution;
    }

    @Override
    public R execute() {
        return execution.executeSync();
    }

    @Override
    public boolean cancel(boolean mayInterruptIfRunning) {
        boolean result = execution.cancel();
        if(mayInterruptIfRunning)
            execution.interrupt();
        return result;
    }

    @Override
    public boolean isCancelled() {
        return execution.isCancelled();
    }
}
