package com.createtelecom.telecom;

import com.createtelecom.config.TelecomConfig;

/**
 * Starting balance values. They are collected here so they can be moved into
 * a server config without touching gameplay code.
 */
public final class TelecomBalance {
    /** RPM at which a tower counts as fully spun up. */
    public static final float TOWER_FULL_RPM = (float) TelecomConfig.TOWER_FULL_RPM.getAsDouble();
    /** Range at level 1 before antenna, amplifier, generation and height. */
    public static final double TOWER_BASE_RANGE = TelecomConfig.TOWER_BASE_RANGE.getAsDouble();
    /** Extra range per tower level. */
    public static final double TOWER_RANGE_PER_LEVEL = TelecomConfig.TOWER_RANGE_PER_LEVEL.getAsDouble();

    public static final double ANTENNA_RANGE_BONUS = TelecomConfig.ANTENNA_RANGE_BONUS.getAsDouble();
    public static final double AMPLIFIER_RANGE_BONUS = TelecomConfig.AMPLIFIER_RANGE_BONUS.getAsDouble();
    public static final double HEIGHT_FACTOR_PER_BLOCK = TelecomConfig.HEIGHT_FACTOR_PER_BLOCK.getAsDouble();
    public static final double MIN_HEIGHT_FACTOR = TelecomConfig.MIN_HEIGHT_FACTOR.getAsDouble();
    public static final double MAX_HEIGHT_FACTOR = TelecomConfig.MAX_HEIGHT_FACTOR.getAsDouble();
    public static final int HEIGHT_SAMPLE_RADIUS = TelecomConfig.HEIGHT_SAMPLE_RADIUS.getAsInt();
    public static final int HEIGHT_SAMPLE_STEP = TelecomConfig.HEIGHT_SAMPLE_STEP.getAsInt();

    public static final double SERVER_BASE_CAPACITY = TelecomConfig.SERVER_BASE_CAPACITY.getAsDouble();
    public static final double SERVER_CAPACITY_PER_LEVEL = TelecomConfig.SERVER_CAPACITY_PER_LEVEL.getAsDouble();
    public static final double SERVER_CAPACITY_PER_RPM = 1.0D;

    public static final double ONLINE_USER_LOAD = TelecomConfig.ONLINE_USER_LOAD.getAsDouble();
    public static final double PENDING_MESSAGE_LOAD = TelecomConfig.PENDING_MESSAGE_LOAD.getAsDouble();
    /** How long a server survives continuous overload before it faults. */
    public static final int OVERLOAD_GRACE_TICKS = TelecomConfig.OVERLOAD_GRACE_TICKS.getAsInt();

    public static final double WIFI_RADIUS = TelecomConfig.WIFI_RADIUS.getAsDouble();

    private TelecomBalance() {
    }
}
