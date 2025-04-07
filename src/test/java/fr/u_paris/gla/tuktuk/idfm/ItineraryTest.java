package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ItineraryTest {

    public Itinerary itinerary;

    @BeforeEach
    public void setup() {
        itinerary = new Itinerary();

        String csvLine = "\"Line 1\";\"0\";\"Station A\";\"2.3000,48.8500\";\"Station B\";\"2.3100,48.8600\";\"00:01\";\"BUS\";\"0.5\";\"2025-03-31T05:49:49\"";
        String csvLine2 = "\"Line 1\";\"0\";\"Station B\";\"2.3100,48.8600\";\"Station C\";\"2.3200,48.8700\";\"00:01\";\"BUS\";\"0.5\";\"2025-03-31T05:49:49\"";

        itinerary.parseLine(csvLine, "");
        itinerary.parseLine(csvLine2, "");
    }

    @Test
    public void testAdjacencyListCreated() {
        StopEntry a = itinerary.getStopEntry("Station A");
        StopEntry b = itinerary.getStopEntry("Station B");
        assertNotNull(a);
        assertNotNull(b);
        List<StopEntry> path = itinerary.dijkstraShortestPath(a, b);
        assertNotNull(path);
    }

    @Test
    public void testShortestPathFound() {
        StopEntry from = itinerary.getStopEntry("Station A");
        StopEntry to = itinerary.getStopEntry("Station B");
        List<StopEntry> path = itinerary.dijkstraShortestPath(from, to);

        assertNotNull(path);
        assertEquals(2, path.size());
        assertEquals("Station A", path.get(0).lname);
        assertEquals("Station B", path.get(1).lname);
    }

    @Test
    public void testNoPathBetweenUnconnectedStations() {
        StopEntry isolated = new StopEntry("Station X", 2.40, 48.90);
        List<StopEntry> path = itinerary.dijkstraShortestPath(isolated, new StopEntry("Station B", 2.31, 48.86));

        assertNull(path); // Unreachable node
    }

    @Test
    public void testMalformedLineIgnored() {
        String badLine = "\"Line 1\";0;Station A;2.30,48.85;Station B"; // Incomplète
        assertDoesNotThrow(() -> itinerary.parseLine(badLine, ""));
    }

    @Test
    public void testGetAllStops() {
        List<StopEntry> stops = itinerary.getAllStops();
        assertEquals(3, stops.size());
    }

    // @Test
    // public void testMergeNearbyStationsSimplifiesGraph() {
    // Itinerary it = new Itinerary();

    // StopEntry s1 = new StopEntry("Merge A", 48.8500, 2.3000);
    // StopEntry s2 = new StopEntry("Merge B", 48.85000001, 2.30000001); // < 0.02
    // km
    // StopEntry far = new StopEntry("Far", 48.8700, 2.3100);
    // it.getOrCreateStopEntry("Merge A", 48.8500, 2.3000);
    // it.getOrCreateStopEntry("Merge B", 48.85000001, 2.30000001);
    // it.getOrCreateStopEntry("Far", 48.8700, 2.3100);

    // it.addingAdjencyList(s1, s2, 0.5f, 1, 0, "X");
    // it.addingAdjencyList(s2, far, 1f, 1, 0, "Z");

    // int before = it.getAllStops().size();

    // it.mergeNearbyStations(0.2); // 200 m

    // int after = it.getAllStops().size();

    // assertTrue(after < before, "Expected fewer stations after merging." +
    // " Before: " + before + ", After: " + after);
    // }

}
