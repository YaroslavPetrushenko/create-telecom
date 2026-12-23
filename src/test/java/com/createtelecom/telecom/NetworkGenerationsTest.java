package com.createtelecom.telecom;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkGenerationsTest {
    @Test
    void defaultLadderIsOrderedFrom2gTo6g() {
        List<NetworkGenerations.Spec> all = NetworkGenerations.all();
        assertEquals(5, all.size());
        for (int i = 0; i < all.size(); i++) {
            assertEquals(i + 2, all.get(i).generation());
            assertEquals((i + 2) + "G", all.get(i).label());
        }
    }

    @Test
    void higherGenerationAddsCapacityAndSpeedButShortensRange() {
        List<NetworkGenerations.Spec> all = NetworkGenerations.all();
        for (int i = 1; i < all.size(); i++) {
            NetworkGenerations.Spec lower = all.get(i - 1);
            NetworkGenerations.Spec higher = all.get(i);
            assertTrue(higher.capacityMultiplier() > lower.capacityMultiplier());
            assertTrue(higher.speedMultiplier() > lower.speedMultiplier());
            assertTrue(higher.rangeMultiplier() < lower.rangeMultiplier());
        }
    }

    @Test
    void outOfRangeGenerationsAreClamped() {
        assertEquals(2, NetworkGenerations.get(-100).generation());
        assertEquals(6, NetworkGenerations.get(99).generation());
        assertEquals(5, NetworkGenerations.get(5).generation());
    }
}
