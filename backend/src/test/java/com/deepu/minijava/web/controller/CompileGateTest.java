package com.deepu.minijava.web.controller;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class CompileGateTest {
    @Test
    void refusesConcurrentRequestsAndReleasesSlots() {
        CompileGate gate = new CompileGate(2, 0, System::nanoTime);
        assertTrue(gate.tryAcquire());
        assertTrue(gate.tryAcquire());
        assertFalse(gate.tryAcquire());
        gate.release();
        assertTrue(gate.tryAcquire());
    }

    @Test
    void allowsABurstThenRefillsAtTheConfiguredRate() {
        AtomicLong clock = new AtomicLong();
        CompileGate gate = new CompileGate(1, 120, clock::get);
        for (int i = 0; i < 10; i++) {
            assertTrue(gate.tryAcquire());
            gate.release();
        }
        assertFalse(gate.tryAcquire());
        clock.addAndGet(Duration.ofMillis(500).toNanos());
        assertTrue(gate.tryAcquire());
        gate.release();
        assertFalse(gate.tryAcquire());
    }
}
