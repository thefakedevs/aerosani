package ru.svocraft.aerosani;

import org.junit.Test;
import static org.junit.Assert.*;

public class AtvDriveTest {
    private final AtvDrive drive = new AtvDrive();

    private double tick(double speed, int throttle, boolean brake) {
        return drive.advance(speed, throttle, brake, 1, 0.25, 0.031, 0.014, 1);
    }

    @Test public void accelerationAndBrakingArePredictable() {
        double v = 0;
        for (int i = 0; i < 80; i++) {
            double next = tick(v, 1, false);
            assertTrue(next >= v && next - v <= 0.031001);
            v = next;
        }
        assertEquals(72, AtvDrive.speedKmh(v));
        double free = tick(v, 0, false);
        assertTrue(free > tick(v, 1, true) && free < v);
        for (int i = 0; i < 16; i++) {
            v = tick(v, 1, true);
            assertTrue(v >= 0);
        }
        assertEquals(0, v, 0);
    }

    @Test public void reverseMustPassThroughAStop() {
        double v = 1;
        int stopped = 0;
        for (int i = 0; i < 60; i++) {
            v = tick(v, -1, false);
            if (v == 0) stopped++;
            if (v < 0) assertTrue(stopped >= 3);
        }
        assertEquals(-0.25, v, 1e-6);
        assertEquals(18, AtvDrive.speedKmh(v));
        assertEquals(0, AtvDrive.turnDegrees(AtvDrive.LOCK, 0, false, false), 0);
        assertTrue(AtvDrive.turnDegrees(AtvDrive.LOCK, v, false, false) > 0);
    }

    @Test public void steeringSoftensAtSpeedAndReturnsToCentre() {
        float slow = 0, fast = 0;
        for (int i = 0; i < 20; i++) {
            slow = AtvDrive.steer(slow, 1, 0, 0.118f, false);
            fast = AtvDrive.steer(fast, 1, 1, 0.118f, false);
        }
        assertEquals(30, Math.toDegrees(slow), 0.01);
        assertTrue(fast > 0 && fast < slow / 2);
        assertTrue(Math.abs(AtvDrive.turnDegrees(fast, 1, false, false)) < 4);
        for (int i = 0; i < 12; i++) slow = AtvDrive.steer(slow, 0, 0.3, 0.118f, false);
        assertEquals(0, slow, 0);
    }

    @Test public void wheelPhaseUsesContactDistanceAndDirection() {
        double circumference = 2 * Math.PI * 6.082 / 16;
        float phase = AtvDrive.roll(circumference, 0, 0.575, 1.75381, true);
        assertEquals(-2 * Math.PI, 1.5 * phase, 0.002);
        assertEquals(-phase, AtvDrive.roll(-circumference, 0, 0.575, 1.75381, false), 0);
        assertEquals(0, AtvDrive.roll(0, 0, 0.575, 1.75381, false), 0);
        assertTrue(AtvDrive.roll(0.7, 0.08, 0.575, 1.75381, true)
            < AtvDrive.roll(0.7, 0.08, 0.575, 1.75381, false));
    }

    @Test public void gaugesReturnToZeroAfterShutdown() {
        assertEquals(0, AtvDrive.revs(0, 0, false, false), 0);
        assertTrue(AtvDrive.revs(0, 0, true, false) > 0);
        assertTrue(AtvDrive.revs(1.2, 1.15f, true, false) <= 8);
        assertEquals(86, AtvDrive.speedKmh(AtvDrive.BOOST));
    }
}
