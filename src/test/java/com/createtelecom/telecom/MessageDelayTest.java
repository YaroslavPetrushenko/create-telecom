package com.createtelecom.telecom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageDelayTest {
    @Test
    void delayIsBoundedAndStrongerSignalIsFaster() {
        int previous = Integer.MAX_VALUE;
        for (int strengthPercent = 0; strengthPercent <= 100; strengthPercent += 10) {
            int delay = MessageDelay.ticks(strengthPercent / 100.0F, false);
            assertTrue(delay >= 20 && delay <= 80, "delay=" + delay);
            assertTrue(delay <= previous, "stronger signal must not be slower");
            previous = delay;
        }
        assertEquals(20, MessageDelay.ticks(1.0F, false));
    }

    @Test
    void overloadAddsTheConfiguredExtraDelay() {
        int normal = MessageDelay.ticks(0.7F, false);
        int overloaded = MessageDelay.ticks(0.7F, true);
        assertEquals(normal + 80, overloaded);
    }
}
