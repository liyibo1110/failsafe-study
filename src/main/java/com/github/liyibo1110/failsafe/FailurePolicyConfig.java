package com.github.liyibo1110.failsafe;

import com.github.liyibo1110.failsafe.function.CheckedBiPredicate;

import java.util.ArrayList;
import java.util.List;

/**
 * 用来处理特殊失败和条件的Policy配置（即运行时抛出特定异常，直接当作运行失败）
 * @author liyibo
 * @date 2026-02-17 18:51
 */
public abstract class FailurePolicyConfig<R> extends PolicyConfig<R> {

    /** 是否根据配置的失败条件来检查异常 */
    boolean exceptionsChecked;

    /** 结果和特定异常，是否算failure */
    List<CheckedBiPredicate<R, Throwable>> failureConditions;

    protected FailurePolicyConfig() {
        failureConditions = new ArrayList<>();
    }

    protected FailurePolicyConfig(FailurePolicyConfig<R> config) {
        super(config);
        exceptionsChecked = config.exceptionsChecked;
        failureConditions = new ArrayList<>(config.failureConditions);
    }

    public boolean isExceptionsChecked() {
        return exceptionsChecked;
    }

    public List<CheckedBiPredicate<R, Throwable>> getFailureConditions() {
        return failureConditions;
    }
}
