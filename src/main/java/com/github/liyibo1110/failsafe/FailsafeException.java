package com.github.liyibo1110.failsafe;

/**
 * 同步调用的failsafe因异常失败时抛出此异常，该异常包装了底层的异常，可以使用Throwable.getCause()来获取失败的原因
 * @author liyibo
 * @date 2026-02-16 22:28
 */
public class FailsafeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public FailsafeException() {}

    public FailsafeException(Throwable t) {
        super(t);
    }
}
