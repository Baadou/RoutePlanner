package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.u_paris.gla.tuktuk.io.NetworkFormat;

import java.time.LocalTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CSVStreamProviderTest {

    private StopEntry stop1, stop2, stop3;
    private Path path;
    private TraceEntry trace;

    @BeforeEach
    void setUp() {
        stop1 = new StopEntry("Stop 1", 48.8566, 2.3522);  // Paris
        stop2 = new StopEntry("Stop 2", 48.8570, 2.3530);
        stop3 = new StopEntry("Stop 3", 48.8575, 2.3540);

        path = new Path(new ArrayList<>(List.of(stop1, stop2, stop3)));

        // Simule un type de trace (ex: "BUS")
        trace = new TraceEntry("Ligne 42", "BUS", "Red");
        trace.addPath(path);

        // Simule la génération des horaires (timetable)
        path.getTotalTraveledTime(TraceEntry.TraceType.BUS); // nécessaire pour init travelDurations
        path.setTime(LocalTime.of(8, 0)); // point de départ
    }

    @Test
    void testHasNextAndNextReturnsValidCSVLine() {
        CSVStreamProvider provider = new CSVStreamProvider(List.of(trace).iterator());

        assertTrue(provider.hasNext(), "Provider should have data to produce");

        String[] csvLine = provider.next();

        assertEquals("Ligne 42", csvLine[NetworkFormat.LINE_INDEX]);
        assertEquals("Red", csvLine[NetworkFormat.LINE_COLOR_INDEX]);
        assertEquals("Stop 1", csvLine[NetworkFormat.START_INDEX]);
        assertEquals("Stop 2", csvLine[NetworkFormat.STOP_INDEX]);
        assertNotNull(csvLine[NetworkFormat.DISTANCE_INDEX]);
        assertNotNull(csvLine[NetworkFormat.DURATION_INDEX]);
        assertEquals("BUS", csvLine[NetworkFormat.TRACE_TYPE_INDEX]);
        assertEquals("0", csvLine[NetworkFormat.VARIANT_INDEX]); // premier segment
        assertNotNull(csvLine[NetworkFormat.DEPARTTIME_INDEX]);
        System.err.println(csvLine[NetworkFormat.TRACE_TYPE_INDEX]);
    }

    @Test
    void testMultipleSegmentsReturned() {
        CSVStreamProvider provider = new CSVStreamProvider(List.of(trace).iterator());

        int segmentCount = 0;
        while (provider.hasNext()) {
            String[] line = provider.next();
            assertNotNull(line);
            segmentCount++;
        }

        // (stop1->stop2) and (stop2->stop3) => 2 segments
        assertEquals(2, segmentCount);
    }

    @Test
    void testNoTraceReturnsNoData() {
        CSVStreamProvider provider = new CSVStreamProvider(Collections.emptyIterator());
        assertFalse(provider.hasNext());
    }
}
