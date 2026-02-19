package com.github.liyibo1110.failsafe.internal;

import java.util.BitSet;

/**
 * 内部使用了BitSet来统计执行结果的CircuitStats实现
 * @author liyibo
 * @date 2026-02-19 15:09
 */
class CountingCircuitStats implements CircuitStats {
    final BitSet bitSet;
    private final int size;

    volatile int currentIndex;
    private volatile int occupiedBits;
    private volatile int successes;
    private volatile int failures;

    public CountingCircuitStats(int size, CircuitStats oldStats) {
        this.bitSet = new BitSet(size);
        this.size = size;
        if(oldStats != null) {
            synchronized(oldStats) {
                copyStats(oldStats);
            }
        }
    }

    void copyStats(CircuitStats oldStats) {
        if(oldStats instanceof CountingCircuitStats) {
            CountingCircuitStats old = (CountingCircuitStats)oldStats;
            int bitsToCopy = Math.min(old.occupiedBits, size);
            int oldIndex = old.currentIndex - bitsToCopy;
            if (oldIndex < 0)
                oldIndex += old.occupiedBits;
            for (int i = 0; i < bitsToCopy; i++, oldIndex = old.indexAfter(oldIndex))
                setNext(old.bitSet.get(oldIndex));
        }else {
            copyExecutions(oldStats);
        }
    }

    @Override
    public void recordSuccess() {
        setNext(true);
    }

    @Override
    public void recordFailure() {
        setNext(false);
    }

    @Override
    public int getExecutionCount() {
        return occupiedBits;
    }

    @Override
    public int getFailureCount() {
        return failures;
    }

    @Override
    public synchronized int getFailureRate() {
        return (int) Math.round(occupiedBits == 0 ? 0 : (double) failures / (double) occupiedBits * 100.0);
    }

    @Override
    public int getSuccessCount() {
        return successes;
    }

    @Override
    public synchronized int getSuccessRate() {
        return (int) Math.round(occupiedBits == 0 ? 0 : (double) successes / (double) occupiedBits * 100.0);
    }

    @Override
    public synchronized void reset() {
        bitSet.clear();
        currentIndex = 0;
        occupiedBits = 0;
        successes = 0;
        failures = 0;
    }

    /**
     * 设置BitSet中下一个位的值，并返回前一个值，如果该位未设置过前一个值，则返回-1
     */
    synchronized int setNext(boolean value) {
        int previousValue = -1;
        if(occupiedBits < size)
            occupiedBits++;
        else
            previousValue = bitSet.get(currentIndex) ? 1 : 0;

        bitSet.set(currentIndex, value);
        currentIndex = indexAfter(currentIndex);

        if(value) {
            if(previousValue != 1)
                successes++;
            if(previousValue == 0)
                failures--;
        }else {
            if(previousValue != 0)
                failures++;
            if(previousValue == 1)
                successes--;
        }

        return previousValue;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder().append('[');
        for(int i = 0; i < occupiedBits; i++) {
            if(i > 0)
                sb.append(bitSet.get(i));
        }
        return sb.append(']').toString();
    }

    /**
     * 返回下一个index,如果是最后一个，则返回第一个
     */
    private int indexAfter(int index) {
        return index == size - 1 ? 0 : index + 1;
    }
}
