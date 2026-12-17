package com.deepu.minijava.web.controller;

import java.time.Duration;
import java.util.function.LongSupplier;

/** A per-instance token bucket and concurrent request limit. No client IPs are stored or trusted. */
final class CompileGate {
    private static final int BURST = 10;
    private final int maxConcurrent;
    private final double tokensPerNano;
    private final LongSupplier clock;
    private long lastRefill;
    private double tokens = BURST;
    private int running;

    CompileGate(int maxConcurrent, int requestsPerMinute, LongSupplier clock) {
        if (maxConcurrent < 1 || requestsPerMinute < 0) {
            throw new IllegalArgumentException("Invalid compilation concurrency or request rate");
        }
        this.maxConcurrent = maxConcurrent;
        this.tokensPerNano = (double) requestsPerMinute / Duration.ofMinutes(1).toNanos();
        this.clock = clock;
        this.lastRefill = clock.getAsLong();
    }

    synchronized boolean tryAcquire() {
        if (running >= maxConcurrent) {
            return false;
        }
        if (tokensPerNano > 0) {
            long now = clock.getAsLong();
            tokens = Math.min(BURST, tokens + (now - lastRefill) * tokensPerNano);
            lastRefill = now;
            if (tokens < 1) {
                return false;
            }
            tokens--;
        }
        running++;
        return true;
    }

    synchronized void release() {
        running--;
    }
}
