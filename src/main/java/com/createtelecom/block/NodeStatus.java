package com.createtelecom.block;

import net.minecraft.util.StringRepresentable;

/** Visual status of a kinetic telecom block; drives the LED indicator art. */
public enum NodeStatus implements StringRepresentable {
    /** No rotation / not running. */
    IDLE,
    /** Running normally. */
    ACTIVE,
    /** Working but stressed or overloaded. */
    WARNING,
    /** Failed and waiting for a manual restart. */
    FAULT;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
