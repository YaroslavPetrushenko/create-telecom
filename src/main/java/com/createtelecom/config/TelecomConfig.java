package com.createtelecom.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-side balance. Values are read on startup/reload by TelecomBalance;
 * a restart is recommended after editing the file.
 */
public final class TelecomConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue TOWER_FULL_RPM;
    public static final ModConfigSpec.DoubleValue TOWER_BASE_RANGE;
    public static final ModConfigSpec.DoubleValue TOWER_RANGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue ANTENNA_RANGE_BONUS;
    public static final ModConfigSpec.DoubleValue AMPLIFIER_RANGE_BONUS;
    public static final ModConfigSpec.DoubleValue HEIGHT_FACTOR_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue MIN_HEIGHT_FACTOR;
    public static final ModConfigSpec.DoubleValue MAX_HEIGHT_FACTOR;
    public static final ModConfigSpec.IntValue HEIGHT_SAMPLE_RADIUS;
    public static final ModConfigSpec.IntValue HEIGHT_SAMPLE_STEP;

    public static final ModConfigSpec.DoubleValue SERVER_BASE_CAPACITY;
    public static final ModConfigSpec.DoubleValue SERVER_CAPACITY_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue ONLINE_USER_LOAD;
    public static final ModConfigSpec.DoubleValue PENDING_MESSAGE_LOAD;
    public static final ModConfigSpec.IntValue OVERLOAD_GRACE_TICKS;
    public static final ModConfigSpec.DoubleValue WIFI_RADIUS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Tower radio balance").push("tower");
        TOWER_FULL_RPM = builder.comment("RPM at which a tower is considered fully spun up")
                .defineInRange("fullRpm", 256.0D, 1.0D, 4096.0D);
        TOWER_BASE_RANGE = builder.defineInRange("baseRange", 38.0D, 1.0D, 4096.0D);
        TOWER_RANGE_PER_LEVEL = builder.defineInRange("rangePerLevel", 6.0D, 0.0D, 100.0D);
        ANTENNA_RANGE_BONUS = builder.defineInRange("antennaBonus", 0.15D, 0.0D, 10.0D);
        AMPLIFIER_RANGE_BONUS = builder.defineInRange("amplifierBonus", 0.12D, 0.0D, 10.0D);
        HEIGHT_FACTOR_PER_BLOCK = builder.defineInRange("heightFactorPerBlock", 0.04D, 0.0D, 1.0D);
        MIN_HEIGHT_FACTOR = builder.defineInRange("minHeightFactor", 0.35D, 0.05D, 1.0D);
        MAX_HEIGHT_FACTOR = builder.defineInRange("maxHeightFactor", 1.60D, 1.0D, 10.0D);
        HEIGHT_SAMPLE_RADIUS = builder.defineInRange("heightSampleRadius", 24, 0, 128);
        HEIGHT_SAMPLE_STEP = builder.defineInRange("heightSampleStep", 12, 1, 64);
        builder.pop();

        builder.comment("Server capacity and overload").push("servers");
        SERVER_BASE_CAPACITY = builder.defineInRange("baseCapacity", 20.0D, 1.0D, 100000.0D);
        SERVER_CAPACITY_PER_LEVEL = builder.defineInRange("capacityPerLevel", 6.0D, 0.0D, 10000.0D);
        ONLINE_USER_LOAD = builder.defineInRange("onlineUserLoad", 1.0D, 0.0D, 10000.0D);
        PENDING_MESSAGE_LOAD = builder.defineInRange("pendingMessageLoad", 5.0D, 0.0D, 10000.0D);
        OVERLOAD_GRACE_TICKS = builder.defineInRange("overloadGraceTicks", 200, 20, 72000);
        builder.pop();

        builder.comment("Home Wi-Fi").push("home");
        WIFI_RADIUS = builder.defineInRange("wifiRadius", 24.0D, 1.0D, 256.0D);
        builder.pop();

        SPEC = builder.build();
    }

    private TelecomConfig() {
    }
}
