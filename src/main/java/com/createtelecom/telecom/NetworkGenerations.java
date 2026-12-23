package com.createtelecom.telecom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Network generations are a separate scale from the numeric tower level.
 * Higher generations trade some range for throughput and capacity.
 */
public final class NetworkGenerations {
    public static final int MIN = 2;
    public static final int MAX = 6;

    public record Spec(int generation, String label, double capacityMultiplier,
                       double rangeMultiplier, double speedMultiplier) {
    }

    private static final List<Spec> SPECS = build();

    private NetworkGenerations() {
    }

    private static List<Spec> build() {
        List<Spec> specs = new ArrayList<>();
        specs.add(new Spec(2, "2G", 1.0, 1.25, 0.50));
        specs.add(new Spec(3, "3G", 1.4, 1.10, 0.80));
        specs.add(new Spec(4, "4G", 2.0, 1.00, 1.40));
        specs.add(new Spec(5, "5G", 3.0, 0.85, 2.50));
        specs.add(new Spec(6, "6G", 4.5, 0.70, 4.00));
        return Collections.unmodifiableList(specs);
    }

    public static List<Spec> all() {
        return SPECS;
    }

    public static Spec get(int generation) {
        int clamped = Math.max(MIN, Math.min(MAX, generation));
        return SPECS.get(clamped - MIN);
    }

    public static int clamp(int generation) {
        return Math.max(MIN, Math.min(MAX, generation));
    }
}
