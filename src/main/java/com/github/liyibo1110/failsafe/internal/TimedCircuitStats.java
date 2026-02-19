package com.github.liyibo1110.failsafe.internal;

import java.time.Duration;
import java.util.Arrays;

/**
 * 用于统计一段时间内执行结果的CircuitStats实现，并对结果进行分组以最小化开销
 * @author liyibo
 * @date 2026-02-19 15:16
 */
class TimedCircuitStats implements CircuitStats {
    static final int DEFAULT_BUCKET_COUNT = 10;
    private final Clock clock;
    private final long bucketSizeMillis;
    private final long windowSizeMillis;

    // 可变的状态
    final Bucket[] buckets;
    private final Stat summary;
    volatile int currentIndex;

    public TimedCircuitStats(int bucketCount, Duration thresholdingPeriod, Clock clock, CircuitStats oldStats) {
        this.clock = clock;
        this.buckets = new Bucket[bucketCount];
        windowSizeMillis = thresholdingPeriod.toMillis();
        bucketSizeMillis = thresholdingPeriod.toMillis() / buckets.length;
        for(int i = 0; i < buckets.length; i++)
            buckets[i] = new Bucket();
        this.summary = new Stat();

        if(oldStats == null) {
            buckets[0].startTimeMillis = clock.currentTimeMillis();
        } else {
            synchronized(oldStats) {
                copyStats(oldStats);
            }
        }
    }

    static class Clock {
        long currentTimeMillis() {
            return System.currentTimeMillis();
        }
    }

    static class Stat {
        int successes;
        int failures;

        void reset() {
            successes = 0;
            failures = 0;
        }

        void add(Bucket bucket) {
            successes += bucket.successes;
            failures += bucket.failures;
        }

        void remove(Bucket bucket) {
            successes -= bucket.successes;
            failures -= bucket.failures;
        }

        @Override
        public String toString() {
            return "[s=" + successes + ", f=" + failures + ']';
        }
    }

    static class Bucket extends Stat {
        long startTimeMillis = -1;

        void reset(long startTimeMillis) {
            this.startTimeMillis = startTimeMillis;
            reset();
        }

        void copyFrom(Bucket other) {
            startTimeMillis = other.startTimeMillis;
            successes = other.successes;
            failures = other.failures;
        }

        @Override
        public String toString() {
            return "[startTime=" + startTimeMillis + ", s=" + successes + ", f=" + failures + ']';
        }
    }

    void copyStats(CircuitStats oldStats) {
        if(oldStats instanceof TimedCircuitStats) {
            TimedCircuitStats old = (TimedCircuitStats)oldStats;
            int bucketsToCopy = Math.min(old.buckets.length, buckets.length);
            int oldIndex = old.indexAfter(old.currentIndex);
            for (int i = 0; i < bucketsToCopy; i++)
                oldIndex = old.indexBefore(oldIndex);

            for (int i = 0; i < bucketsToCopy; i++) {
                if (i != 0) {
                    oldIndex = old.indexAfter(oldIndex);
                    currentIndex = nextIndex();
                }
                buckets[currentIndex].copyFrom(old.buckets[oldIndex]);
                summary.add(buckets[currentIndex]);
            }
        }else {
            buckets[0].startTimeMillis = clock.currentTimeMillis();
            copyExecutions(oldStats);
        }
    }

    @Override
    public synchronized void recordSuccess() {
        getCurrentBucket().successes++;
        summary.successes++;
    }

    @Override
    public synchronized void recordFailure() {
        getCurrentBucket().failures++;
        summary.failures++;
    }

    @Override
    public int getExecutionCount() {
        return summary.successes + summary.failures;
    }

    @Override
    public int getFailureCount() {
        return summary.failures;
    }

    @Override
    public synchronized int getFailureRate() {
        int executions = getExecutionCount();
        return (int) Math.round(executions == 0 ? 0 : (double) summary.failures / (double) executions * 100.0);
    }

    @Override
    public int getSuccessCount() {
        return summary.successes;
    }

    @Override
    public synchronized int getSuccessRate() {
        int executions = getExecutionCount();
        return (int) Math.round(executions == 0 ? 0 : (double) summary.successes / (double) executions * 100.0);
    }

    @Override
    public synchronized void reset() {
        long startTimeMillis = clock.currentTimeMillis();
        for (Bucket bucket : buckets) {
            bucket.reset(startTimeMillis);
            startTimeMillis += bucketSizeMillis;
        }
        summary.reset();
        currentIndex = 0;
    }

    synchronized Bucket getCurrentBucket() {
        Bucket previousBucket, currentBucket = buckets[currentIndex];
        long currentTime = clock.currentTimeMillis();
        long timeDiff = currentTime - currentBucket.startTimeMillis;
        if (timeDiff >= bucketSizeMillis) {
            int bucketsToMove = (int) (timeDiff / bucketSizeMillis);
            if (bucketsToMove <= buckets.length) {
                // Reset some buckets
                do {
                    currentIndex = nextIndex();
                    previousBucket = currentBucket;
                    currentBucket = buckets[currentIndex];
                    long bucketStartTime = currentBucket.startTimeMillis == -1 ?
                            previousBucket.startTimeMillis + bucketSizeMillis :
                            currentBucket.startTimeMillis + windowSizeMillis;
                    summary.remove(currentBucket);
                    currentBucket.reset(bucketStartTime);
                    bucketsToMove--;
                } while (bucketsToMove > 0);
            } else {
                // Reset all buckets
                reset();
            }
        }

        return currentBucket;
    }

    private int nextIndex() {
        return (currentIndex + 1) % buckets.length;
    }

    private int indexBefore(int index) {
        return index == 0 ? buckets.length - 1 : index - 1;
    }

    private int indexAfter(int index) {
        return index == buckets.length - 1 ? 0 : index + 1;
    }

    @Override
    public String toString() {
        return "TimedCircuitStats[summary=" + summary + ", buckets=" + Arrays.toString(buckets) + ']';
    }
}
