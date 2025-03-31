package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

import fr.u_paris.gla.tuktuk.utils.GPS;

public class OpenRouteServiceTest {

    private static final String TEST_CSV_PATH = "src/test/resources/fr/u_paris/gla/tuktuk/test_stations.csv";
    private static List<StopEntry> stops;

    @BeforeAll
    public static void setup() {
        IDFMNetworkExtractor.extractIDFM(TEST_CSV_PATH);
        stops = IDFMNetworkExtractor.getAllStops();
        assertFalse(stops.isEmpty(), "The list of stops should not be empty.");
    }

    @Test
    public void testFindNearestStopReturnsAResult() {
        double lat = 48.85;
        double lon = 2.35;

        StopEntry nearest = OpenRouteService.findNearestStop(stops, lat, lon);
        assertNotNull(nearest, "Should find the nearest stop.");
        System.out.println("Nearest stop: " + nearest);
    }

    @Test
    public void testFindNearestStopReturnsExpectedType() {
        StopEntry result = OpenRouteService.findNearestStop(stops, 48.85, 2.35);
        assertTrue(result instanceof StopEntry);
    }

    @Test
    public void testFindNearestStopIsClosest() {
        StopEntry manualNearest = stops.stream()
                .min((s1, s2) -> Double.compare(
                        GPS.distance(48.85, 2.35, s1.latitude, s1.longitude),
                        GPS.distance(48.85, 2.35, s2.latitude, s2.longitude)))
                .orElse(null);

        StopEntry serviceNearest = OpenRouteService.findNearestStop(stops, 48.85, 2.35);
        assertEquals(manualNearest, serviceNearest, "The resolved nearest should match manual calculation.");
    }
        
}