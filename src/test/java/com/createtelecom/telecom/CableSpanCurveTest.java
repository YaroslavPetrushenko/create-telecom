package com.createtelecom.telecom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CableSpanCurveTest {
    @Test
    void curvePassesThroughBothAnchors() {
        double startX = 1.25, startY = 4.0, startZ = 2.5;
        double endX = 9.25, endY = 6.0, endZ = 8.5;
        double sag = CableCurve.sagForHorizontal(Math.hypot(endX - startX, endZ - startZ));

        assertEquals(startX, CableCurve.lerp(startX, endX, 0.0), 1.0e-9);
        assertEquals(startY, CableCurve.y(startY, endY, sag, 0.0), 1.0e-9);
        assertEquals(startZ, CableCurve.lerp(startZ, endZ, 0.0), 1.0e-9);
        assertEquals(endX, CableCurve.lerp(startX, endX, 1.0), 1.0e-9);
        assertEquals(endY, CableCurve.y(startY, endY, sag, 1.0), 1.0e-9);
        assertEquals(endZ, CableCurve.lerp(startZ, endZ, 1.0), 1.0e-9);
    }

    @Test
    void midpointSagsByTheComputedAmount() {
        double sag = CableCurve.sagForHorizontal(10.0);
        assertTrue(sag > 0.0);
        assertEquals(8.0 - sag, CableCurve.y(8.0, 8.0, sag, 0.5), 1.0e-9);
    }

    @Test
    void sagIsCappedAndVerticalSpansStayStraight() {
        assertEquals(0.0, CableCurve.sagForHorizontal(0.0), 1.0e-9);
        assertTrue(CableCurve.sagForHorizontal(100.0) <= CableCurve.MAX_SAG);
        assertTrue(CableCurve.sagForHorizontal(3.0) >= CableCurve.MIN_SAG);
    }
}
