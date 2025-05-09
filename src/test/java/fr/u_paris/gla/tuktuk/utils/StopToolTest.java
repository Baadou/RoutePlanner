package fr.u_paris.gla.tuktuk.utils;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StopToolsTest {

    @Test
    void testGenerateKeyFormatsCorrectly() {
        String key = StopTools.generateKey("  Paris Gare  ", 48.8566, 2.3522);
        assertEquals("Paris Gare@48,85660,2,35220", key);
    }

    @Test
    void testGenerateKeyWithNegativeCoords() {
        String key = StopTools.generateKey("Nice", -43.7102, -7.2620);
        assertEquals("Nice@-43,71020,-7,26200", key);
    }

    @Test
    void testIsCloseEnoughTrueWithinThreshold() {
        StopEntry a = new StopEntry("A", 48.8566, 2.3522);
        StopEntry b = new StopEntry("B", 48.8567, 2.3523);

        boolean result = StopTools.isCloseEnough(a, b, 0.2);
        assertTrue(result, "Stations should be considered close enough");
    }

    @Test
    void testIsCloseEnoughFalseBeyondThreshold() {
        StopEntry a = new StopEntry("A", 48.8566, 2.3522);
        StopEntry b = new StopEntry("B", 48.8666, 2.3622);

        boolean result = StopTools.isCloseEnough(a, b, 0.2);
        assertFalse(result, "Stations should not be considered close enough");
    }

    @Test
    void testComputeDistanceReturnsPositive() {
        StopEntry a = new StopEntry("A", 48.8566, 2.3522);
        StopEntry b = new StopEntry("B", 48.8570, 2.3525);

        double dist = StopTools.computeDistance(a, b);
        assertTrue(dist > 0.0);
        assertTrue(dist < 0.1); // within 100m roughly
    }

    @Test
    void testComputeDistanceZeroForSamePoint() {
        StopEntry a = new StopEntry("Same", 48.8566, 2.3522);
        StopEntry b = new StopEntry("Same", 48.8566, 2.3522);

        double dist = StopTools.computeDistance(a, b);
        assertEquals(0.0, dist, 0.000001);
    }
}
