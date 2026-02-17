package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.spi.PolicyExecutor;

/**
 * 处理请求的规则
 * @author liyibo
 * @date 2026-02-16 01:19
 */
public interface Policy<R> {

    PolicyConfig<R> getConfig();

    PolicyExecutor<R> toExecutor(int policyIndex);
}
