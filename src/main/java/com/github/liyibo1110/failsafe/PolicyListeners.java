package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.event.EventListener;
import com.github.liyibo1110.failsafe.event.ExecutionCompletedEvent;

/**
 * 为一个policy的运行结果配置监听器
 * @author liyibo
 * @date 2026-02-18 11:11
 */
public interface PolicyListeners<S, R> {

    S onSuccess(EventListener<ExecutionCompletedEvent<R>> listener);

    /**
     * policy无法处理execution时，注册要调用的listener，代表policy无法产生成功的结果
     * 注意：会忽略listener内部抛出的任何异常，如果想为执行失败提供替代结果，要使用Fallback
     */
    S onFailure(EventListener<ExecutionCompletedEvent<R>> listener);
}
