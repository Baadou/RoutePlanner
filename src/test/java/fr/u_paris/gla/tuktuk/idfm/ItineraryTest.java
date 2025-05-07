package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ItineraryTest {

    private Itinerary itinerary;

    @BeforeEach
    public void setup() {
        itinerary = new Itinerary();

        String csvLine = "\"Line 1\";\"0\";\"Station A\";\"48.8500,2.3000\";\"Station B\";\"48.8600,2.3100\";\"00:01\";\"BUS\";\"0.5\";\"2025-03-31T05:49:49\";FFFFFF\"";
        String csvLine2 = "\"Line 1\";\"0\";\"Station B\";\"48.8600,2.3100\";\"Station C\";\"48.8700,2.3200\";\"00:01\";\"BUS\";\"0.5\";\"2025-03-31T05:49:49\";FFFFFF\"";

        itinerary.parseLine(csvLine, "");
        itinerary.parseLine(csvLine2, "");
    }

    @Test
    public void testAdjacencyListCreated() {
        StopEntry a = itinerary.findStopsStartingWith("Station A").getFirst();
        ;
        StopEntry b = itinerary.findStopsStartingWith("Station B").getFirst();
        assertNotNull(a);
        assertNotNull(b);
        List<Itinerary.PathState> paths = itinerary.findTopKDistinctPaths(a, b, 5);
        assertNotNull(paths);
        assertFalse(paths.isEmpty());
    }

    @Test
    public void testShortestPathFound() {
        StopEntry from = itinerary.findStopsStartingWith("Station A").getFirst();
        StopEntry to = itinerary.findStopsStartingWith("Station B").getFirst();
        List<Itinerary.PathState> results = itinerary.findTopKDistinctPaths(from, to, 5);
        assertNotNull(results);
        assertFalse(results.isEmpty());
        List<Itinerary.PathState> path = itinerary.finalStatetoFullPath(results.get(0));

        assertEquals("Station A", path.get(0).stop.lname);
        assertEquals("Station B", path.get(path.size() - 1).stop.lname);
    }

    @Test
    public void testNoPathBetweenUnconnectedStations() {
        StopEntry isolated = new StopEntry("Station X", 2.40, 48.90);
        StopEntry destination = itinerary.findStopsStartingWith("Station B").getFirst();

        List<Itinerary.PathState> result = itinerary.findTopKDistinctPaths(isolated, destination, 5);
        assertTrue(result.isEmpty());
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
}
