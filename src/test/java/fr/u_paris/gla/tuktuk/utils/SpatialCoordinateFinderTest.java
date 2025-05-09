package fr.u_paris.gla.tuktuk.utils;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SpatialCoordinateFinderTest {

    private SpatialCoordinateFinder finder;

    @BeforeEach
    void setUp() {
        finder = new SpatialCoordinateFinder();
    }

    @Test
    void testGetSpatialKeyConsistency() {
        String key1 = SpatialCoordinateFinder.getSpatialKey(48.8566, 2.3522);
        String key2 = SpatialCoordinateFinder.getSpatialKey(48.8566, 2.3522);
        assertEquals(key1, key2);

        String key3 = SpatialCoordinateFinder.getSpatialKey(48.8566 + 0.01, 2.3522);
        assertNotEquals(key1, key3);
    }

    @Test
    void testGetOrCreateStopEntryCreatesNewStop() {
        Map<String, StopEntry> map = new HashMap<>();
        StopEntry stop = finder.getOrCreateStopEntry("Paris", 48.8566, 2.3522, map);
        assertNotNull(stop);
        assertEquals("Paris", stop.lname);
        assertEquals(1, finder.values().stream().mapToInt(List::size).sum());
    }

    @Test
    void testGetOrCreateStopEntryMergesCloseStops() {
        Map<String, StopEntry> map = new HashMap<>();
        StopEntry stop1 = finder.getOrCreateStopEntry("Paris", 48.8566, 2.3522, map);
        StopEntry stop2 = finder.getOrCreateStopEntry("Duplicate", 48.856601, 2.352199, map);

        assertSame(stop1, stop2);
        assertEquals(1, finder.mergecount);
    }

    @Test
    void testGetNearbyStopsFindsExpected() {
        StopEntry stop = new StopEntry("Nearby", 48.8566, 2.3522);
        String key = SpatialCoordinateFinder.getSpatialKey(48.8566, 2.3522);
        finder.computeIfAbsent(key, k -> new ArrayList<>()).add(stop);

        List<StopEntry> nearby = finder.getNearbyStops(48.8566, 2.3522, 0.2);
        assertTrue(nearby.contains(stop));
    }

    @Test
    void testGetStopEntryAndAddFindsExact() {
        StopEntry existing = new StopEntry("Existing", 48.8566, 2.3522);
        String key = SpatialCoordinateFinder.getSpatialKey(48.8566, 2.3522);
        finder.computeIfAbsent(key, k -> new ArrayList<>()).add(existing);

        StopEntry unidentified = new StopEntry("Unidentified", 48.8566, 2.3522);
        Optional<StopEntry> result = finder.getStopEntryAndAdd(unidentified);
        assertTrue(result.isPresent());
        assertEquals(existing, result.get());
    }

    @Test
    void testGetStopEntryAndAddReturnsEmptyAndAdds() {
        StopEntry newStop = new StopEntry("New", 47.8566, 2.3522);
        Optional<StopEntry> result = finder.getStopEntryAndAdd(newStop);

        assertTrue(result.isEmpty());

        String key = SpatialCoordinateFinder.getSpatialKey(47.8566, 2.3522);
        List<StopEntry> stored = finder.getOrDefault(key, Collections.emptyList());
        assertTrue(stored.contains(newStop));
    }
}
