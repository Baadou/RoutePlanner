package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class TraceEntryTest {

    private TraceEntry busLine;

    @BeforeEach
    void setup() {
        // ligne de bus normale
        busLine = new TraceEntry("38", "Bus", "blue");
    }

    @Test
    void testConstructor_AssignsCorrectType() {
        assertEquals(TraceEntry.TraceType.BUS, busLine.getType());
        assertEquals("38", busLine.lname);
        assertEquals("blue", busLine.color);
    }

    @Test
    void testConstructor_DetectsNoctilienCorrectly() {
        TraceEntry noctilien = new TraceEntry("N45", "Bus", "black");
        assertEquals(TraceEntry.TraceType.NOCTILIEN, noctilien.getType());
    }

    @Test
    void testAddAndGetPaths() {
        StopEntry stop1 = new StopEntry("A", 2.3, 48.5);
        StopEntry stop2 = new StopEntry("B", 2.4, 48.5);
        List<StopEntry> stops = Arrays.asList(stop1, stop2);
        busLine.addPath(stops);
        List<Path> returnedPaths = busLine.getPaths();
        assertEquals(1, returnedPaths.size());
    }

    @Test
    void testCleanPaths_CallsCleanOnEachPath() {
        TraceEntry busLine = new TraceEntry("38", "Bus", "blue");

        StopEntry stop1 = new StopEntry("A", 2.3, 48.5);
        StopEntry stop2 = new StopEntry("B", 2.4, 48.5);
        List<StopEntry> path1 = Arrays.asList(stop1, stop2, stop2, stop1);

        StopEntry stop3 = new StopEntry("A", 2.3, 48.5);
        StopEntry stop4 = new StopEntry("B", 2.4, 48.5);
        List<StopEntry> path2 = Arrays.asList(stop4, stop3);

        busLine.addPath(path2);
        busLine.addPath(path1);

        busLine.cleanPaths();

        List<Path> cleanedPaths = busLine.getPaths();

        assertAll(
                () -> assertEquals(2, cleanedPaths.size()),
                () -> assertEquals(Arrays.asList(stop4, stop3), cleanedPaths.get(0).getPath()),
                () -> assertEquals(Arrays.asList(stop1, stop2, stop1), cleanedPaths.get(1).getPath()) // expected
                                                                                                      // cleaned version
        );
    }

    @Test
    void testFillHoraire_AssignsTimeCorrectly() {
        // PathMock will simulate travel time of 10 minutes

        busLine = new TraceEntry("38", "Bus", "blue");
        StopEntry stop1 = new StopEntry("A", 2.3, 48.5);
        StopEntry stop2 = new StopEntry("B", 2.4, 48.5);
        List<StopEntry> path1 = Arrays.asList(stop1, stop2);

        StopEntry stop3 = new StopEntry("A", 2.3, 48.5);
        StopEntry stop4 = new StopEntry("B", 2.4, 48.5);
        List<StopEntry> path2 = Arrays.asList(stop4, stop3);

        busLine.addPath(path1);
        busLine.addPath(path2);
        busLine.fillHoraire();

        List<Path> path = busLine.getPaths();
        assertNotNull(path.get(0).getTimeTable());
        assertNotNull(path.get(1).getTimeTable());

    }

    @Test
    void testIsNotValidTime_insameday() {
        LocalTime debut = LocalTime.of(5, 30);
        LocalTime fin = LocalTime.of(23, 30);
        LocalTime current = LocalTime.of(12, 30);

        assertFalse(TraceEntry.isNotValidTimeRange(current, debut, fin), "test in same day");
        current = LocalTime.of(4, 30);
        assertTrue(TraceEntry.isNotValidTimeRange(current, debut, fin), "test in same day");
        current = LocalTime.of(23, 41);
        assertTrue(TraceEntry.isNotValidTimeRange(current, debut, fin), "test in same day");

    }

    @Test
    void testIsNotValidTime_crossingMidnight() {
        LocalTime debut = LocalTime.of(5, 30);
        LocalTime fin = LocalTime.of(1, 30);
        LocalTime current = LocalTime.of(2, 30);

        assertTrue(TraceEntry.isNotValidTimeRange(current, debut, fin), "test croissing Midnight");
        current = LocalTime.of(6, 30);
        assertFalse(TraceEntry.isNotValidTimeRange(current, debut, fin), "test croissing Midnight");

    }

    @Test
    public void testGetPathWithBifurcationIndices() {
        // Setup stops, paths, trace, et bifurcations simulées
        StopEntry stop1 = new StopEntry("A", 2.3, 48.5);
        StopEntry stop2 = new StopEntry("B1", 2.4, 48.5);
        StopEntry stop3 = new StopEntry("B2", 2.4, 48.5);
        StopEntry stop4 = new StopEntry("C", 2.3, 48.5);
        StopEntry stop5 = new StopEntry("D1", 2.3, 48.5);
        StopEntry stop6 = new StopEntry("D2", 2.3, 48.5);
        StopEntry stop7 = new StopEntry("E", 2.4, 48.5);
        ArrayList<StopEntry> path1 = new ArrayList<>(List.of(stop1, stop2, stop4, stop5, stop7));
        Path path1_ = new Path(path1);
        ArrayList<StopEntry> path2 = new ArrayList<>(List.of(stop1, stop3, stop4, stop6, stop7));
        Path path_2 = new Path(path2);
        TraceEntry trace = new TraceEntry("B", "metro", "blue");
        trace.addPath(path1_);
        trace.addPath(path_2);
        trace.setAllBifucation();
        List<Integer> bifurcations = List.of(1, 1); // exemple de chemin

        Path finalPath = trace.getPathWithBifurcationIndices(bifurcations, stop1);

        assertNotNull(finalPath);
        assertEquals(path1_, finalPath);

        bifurcations = List.of(1, 2); // exemple de chemin

        finalPath = trace.getPathWithBifurcationIndices(bifurcations, stop1);

        assertNotNull(finalPath);
        assertEquals(path_2, finalPath);
    }

}
