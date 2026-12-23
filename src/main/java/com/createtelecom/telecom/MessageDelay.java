package com.createtelecom.telecom;

/** Pure calculation of phone message latency (kept free of Minecraft types). */
public final class MessageDelay {
    public static final int BASE_TICKS = 20;
    public static final int MAX_LATENCY_TICKS = 60;
    public static final int OVERLOAD_EXTRA_TICKS = 80;

    private MessageDelay() {
    }

    public static int ticks(float signalStrength, boolean overloaded) {
        float clamped = Math.max(0.0F, Math.min(1.0F, signalStrength));
        return BASE_TICKS
                + Math.round(MAX_LATENCY_TICKS * (1.0F - clamped))
                + (overloaded ? OVERLOAD_EXTRA_TICKS : 0);
    }
}
