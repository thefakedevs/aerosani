package ru.svocraft.aerosani;

import org.junit.Test;
import static org.junit.Assert.*;
import static ru.svocraft.aerosani.AtvMotor.Band.*;

public class AtvMotorTest {
    @Test public void loopRatesAreContinuousAndMatchAcrossTheFade() {
        float previous = 0;
        int overlap = 0;
        for (int i = 0; i <= 800; i++) {
            float rpm = i / 100f;
            float low = IDLE.gain(rpm), high = LOAD.gain(rpm);
            assertEquals(1, low * low + high * high, 1e-5);
            assertTrue(high >= previous && high - previous < 0.02);
            previous = high;
            for (var band : AtvMotor.Band.values())
                assertTrue(band.pitch(rpm) >= 0.5 && band.pitch(rpm) <= 2);
            if (low > 0 && high > 0) {
                overlap++;
                assertEquals(21.7 * IDLE.pitch(rpm), 57.9 * LOAD.pitch(rpm), 0.001);
            }
        }
        assertTrue(overlap > 100);
        assertEquals(1, IDLE.gain(1.15f), 0);
        assertEquals(1, LOAD.gain(7.9f), 0);
    }

    @Test public void coastingKeepsTheMotorAudibleAndReverseDoesNotPitchDown() {
        float idle = AtvDrive.revs(0, 0, true, false);
        float rev = AtvDrive.revs(-0.25, -1, true, true);
        float coast = AtvDrive.revs(1, 0, true, false);
        float cruise = AtvDrive.revs(1, 1, true, false);
        assertTrue(idle > 0 && coast > idle && cruise > coast);
        assertTrue(rev > idle && rev < cruise);
        assertTrue(IDLE.pitch(rev) > IDLE.pitch(idle));
        assertEquals(AtvMotor.volume(rev, 1), AtvMotor.volume(rev, -1), 0);
        assertTrue(AtvMotor.volume(idle, 0) > 0);
        assertTrue(AtvMotor.volume(coast, 0) < AtvMotor.volume(cruise, 1));
        assertEquals(coast, AtvDrive.revs(1, -1, true, false), 0);
        assertEquals(0, AtvMotor.volume(AtvDrive.revs(1, 1, false, false), 1), 0);
        assertTrue(AtvMotor.volume(8, 1.15f) <= 1);
    }
}
