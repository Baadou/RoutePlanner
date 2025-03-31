package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

import fr.u_paris.gla.tuktuk.utils.GPS;

public class OpenRouteServiceTest {

    private static List<StopEntry> stops;

    @BeforeAll
    public static void setup() {
        stops = new ArrayList<>();
        stops.add(new StopEntry("Châtelet", 48.8584, 2.3470));
        stops.add(new StopEntry("Nation", 48.8480, 2.3950));
        stops.add(new StopEntry("Bastille", 48.8530, 2.3690));
    }

    @Test
    public void testFindNearestStopReturnsResult() {
        double lat = 48.8540;
        double lon = 2.3700;

        StopEntry nearest = OpenRouteService.findNearestStop(stops, lat, lon);
        assertNotNull(nearest);
        System.out.println("Nearest stop: " + nearest.lname);
    }

    @Test
    public void testFindNearestStopIsCorrect() {
        double lat = 48.8540;
        double lon = 2.3700;

        StopEntry manual = stops.stream()
                .min((s1, s2) -> Double.compare(
                        GPS.distance(lat, lon, s1.latitude, s1.longitude),
                        GPS.distance(lat, lon, s2.latitude, s2.longitude)))
                .orElse(null);

        StopEntry viaService = OpenRouteService.findNearestStop(stops, lat, lon);
        assertEquals(manual, viaService, "Le résultat doit être identique au calcul manuel.");
    }

    @Test
    public void testFindNearestStopTypeIsCorrect() {
        StopEntry result = OpenRouteService.findNearestStop(stops, 48.85, 2.36);
        assertTrue(result instanceof StopEntry);
    }

    @Test
    public void testFindNearestStopWithEmptyList() {
        List<StopEntry> empty = new ArrayList<>();
        StopEntry result = OpenRouteService.findNearestStop(empty, 48.85, 2.35);
        assertNull(result, "Doit retourner null si la liste est vide.");
    }
}
