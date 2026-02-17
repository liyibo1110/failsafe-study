package com.github.liyibo1110.failsafe;

import java.time.Duration;

/**
 * 负责跟踪同步执行，并根据一个或多个policy处理失败情况。
 * 执行结果必须通过record方法之一进行明确记录
 * @author liyibo
 * @date 2026-02-17 11:32
 */
public interface Execution<R> extends ExecutionContext<R> {

    /**
     * 记录并且完成这次的成功运行
     */
    void complete();

    /**
     * 是否完成或是否可以重试，只有当所有policy都执行完成，该任务才被视为完成
     */
    boolean isComplete();

    /**
     * 返回下一个retry的延迟时间，如果尚未执行，则为0
     */
    Duration getDelay();

    void record(R result,Throwable exception);

    void recordResult(R result);

    void recordException(Throwable exception);
}
