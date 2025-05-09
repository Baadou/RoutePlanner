package fr.u_paris.gla.tuktuk.idfm;



import fr.u_paris.gla.tuktuk.idfm.TraceEntry.TraceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PathTest {

    private StopEntry stop1, stop2, stop3;
    private Path path;

    @BeforeEach
    void setUp() {
        stop1 = new StopEntry("Stop 1", 48.8566, 2.3522);  // Paris
        stop2 = new StopEntry("Stop 2", 48.8666, 2.3622);  // Nearby
        stop3 = new StopEntry("Stop 3", 48.8766, 2.3722);  // Nearby

        path = new Path(Arrays.asList(stop1, stop2, stop3));
    }

    @Test
    void testGetStop_ValidIndex() {
        assertEquals(stop1, path.getStop(0));
        assertEquals(stop3, path.getStop(2));
    }

    @Test
    void testGetStop_InvalidIndex() {
        assertNull(path.getStop(5));
    }

    @Test
    void testSetStop_ValidIndex() {
        StopEntry newStop = new StopEntry("New Stop", 48.88, 2.35);
        path.setStop(1, newStop);
        assertEquals(newStop, path.getStop(1));
    }

    @Test
    void testSetStop_InvalidIndex() {
        StopEntry newStop = new StopEntry("New Stop", 48.88, 2.35);
        path.setStop(5, newStop);
        assertEquals(stop2, path.getStop(1));  // unchanged
    }

    @Test
    void testClean_RemovesConsecutiveDuplicates() {
        Path duplicatePath = new Path(Arrays.asList(stop1, stop1, stop2, stop2, stop3));
        duplicatePath.clean();
        List<StopEntry> cleanedStops = duplicatePath.getPath();
        assertEquals(3, cleanedStops.size());
        assertEquals(stop1, cleanedStops.get(0));
        assertEquals(stop2, cleanedStops.get(1));
        assertEquals(stop3, cleanedStops.get(2));
    }

    @Test
    void testHasLoop_NoLoop() {
        assertFalse(path.hasLoop());
    }

    @Test
    void testHasLoop_WithLoop() {
        Path loopPath = new Path(Arrays.asList(stop1, stop2, stop1));
        assertTrue(loopPath.hasLoop());
    }

    @Test
    void testGetSize() {
        assertEquals(3, path.getSize());
    }

    
    @Test
    void testGetTotalTraveledTime() {
        Duration duration = path.getTotalTraveledTime(TraceType.BUS);
        assertNotNull(duration);
        assertTrue(duration.getSeconds() > 0);
    }

    @Test
    void testSetTimeAndTimeTable() {
        path.getTotalTraveledTime(TraceType.BUS); // Required before setTime
        LocalTime firstTime = LocalTime.of(8, 0);
        path.setTime(firstTime);
        List<LocalTime> times = path.getTimeTable();
        assertEquals(firstTime, times.get(0));
        assertEquals(3, times.size());
    }

    @Test
    void testGetPathReturnsCopy() {
        List<StopEntry> originalPath = path.getPath();
        originalPath.set(0, stop3);
        assertEquals(stop1, path.getStop(0)); // original is unchanged
    }
}
