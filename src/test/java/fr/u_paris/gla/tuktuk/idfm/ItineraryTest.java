package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ItineraryTest {

    public Itinerary itinerary;

    @BeforeEach
    public void setup() {
        itinerary = new Itinerary();

        String csvLine = "\"Line 1\";0;Station A;2.30,48.85;Station B;2.31,48.86;00:02;0.5";
        itinerary.parseLine(csvLine, "");
        String csvLine2 = "\"Line 2\";0;Station B;2.31,48.86;Station A;2.30,48.85;00:02;0.5";
        itinerary.parseLine(csvLine2, "");
    }

    @Test
    public void testAdjacencyListCreated() {
        StopEntry a = new StopEntry("Station A", 2.30, 48.85);
        StopEntry b = new StopEntry("Station B", 2.31, 48.86);
        List<StopEntry> path = itinerary.dijkstraShortestPath(a, b);
        assertNotNull(path);
    }

    @Test
    public void testShortestPathFound() {
        StopEntry from = new StopEntry("Station A", 2.30, 48.85);
        StopEntry to = new StopEntry("Station B", 2.31, 48.86);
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
}
