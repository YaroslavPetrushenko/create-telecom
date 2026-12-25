package com.createtelecom.telecom;

/** Pure math for the sagging span curve; independent of Minecraft classes so it is unit-testable. */
public final class CableCurve {
    public static final double MAX_SAG = 3.0D;
    public static final double MIN_SAG = 0.18D;
    public static final double SAG_PER_BLOCK = 0.12D;

    private CableCurve() {
    }

    public static double sagForHorizontal(double horizontal) {
        if (horizontal < 0.5D) {
            return 0.0D;
        }
        return Math.min(MAX_SAG, Math.max(MIN_SAG, horizontal * SAG_PER_BLOCK));
    }

    public static double y(double startY, double endY, double sag, double t) {
        return startY + (endY - startY) * t - 4.0D * sag * t * (1.0D - t);
    }

    public static double lerp(double from, double to, double t) {
        return from + (to - from) * t;
    }
}
