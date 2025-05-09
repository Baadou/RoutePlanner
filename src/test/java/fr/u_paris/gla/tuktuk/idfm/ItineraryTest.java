package fr.u_paris.gla.tuktuk.idfm;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.u_paris.gla.tuktuk.utils.SpatialCoordinateFinder;

class ItineraryTest {

    @TempDir
    Path tempDir;
    private Itinerary itinerary;

    @BeforeEach
    void setUp() throws Exception {
        itinerary = new Itinerary();
        // reset internal finder state if needed
        Field finderField = Itinerary.class.getDeclaredField("finder");
        finderField.setAccessible(true);
        finderField.set(itinerary, new SpatialCoordinateFinder());
    }

    @Test
    void addingAdjencyList_createsEdgeAndGetLineAtStop() throws Exception {
        // Prepare
        StopEntry from = new StopEntry("A", 0.0, 0.0);
        StopEntry to = new StopEntry("B", 0.1, 0.1);
        Itinerary.TransportInfo info = new Itinerary.TransportInfo("L1", "BUS", "#FFF");
        // Invoke private addingAdjencyList
        Method addAdj = Itinerary.class.getDeclaredMethod("addingAdjencyList", StopEntry.class, StopEntry.class,
                float.class, int.class, int.class, Itinerary.TransportInfo.class);
        addAdj.setAccessible(true);
        addAdj.invoke(itinerary, from, to, 1.0f, 2, 30, info);
        // Verify via public getLineAtStop
        Map<String, String> lines = itinerary.getLineAtStop(from);
        assertEquals(1, lines.size());
        assertEquals("BUS", lines.get("L1"));
    }

    @Test
    void addTemporaryStop_and_removeTemporaryStop_modifyStationsAndAdjacency() {
        // Add two temporary stops within walking distance
        StopEntry s1 = itinerary.addTemporaryStop(0.0, 0.0, "S1");
        StopEntry s2 = itinerary.addTemporaryStop(0.001, 0.001, "S2");
        // Both should appear in getAllStops
        List<StopEntry> stops = itinerary.getAllStops();
        assertTrue(stops.contains(s1));
        assertTrue(stops.contains(s2));
        // Remove s1
        itinerary.removeTemporaryStop(s1);
        stops = itinerary.getAllStops();
        assertFalse(stops.contains(s1));
        assertTrue(stops.contains(s2));
    }

    @Test
    void findStopsStartingWith_worksOnStationNames() {
        StopEntry s1 = itinerary.addTemporaryStop(0, 0, "ParisCentral");
        StopEntry s2 = itinerary.addTemporaryStop(1, 1, "ParisNord");
        List<StopEntry> results = itinerary.findStopsStartingWith("Paris");
        assertEquals(2, results.size());
        assertTrue(results.contains(s1) && results.contains(s2));
    }

    @Test
    void findStopWithNameAndLine_returnsCorrectStation() throws Exception {
        // Setup a station with a service line
        StopEntry s = itinerary.addTemporaryStop(0, 0, "StationX");
        // Add an edge manually
        Itinerary.TransportInfo info = new Itinerary.TransportInfo("12", "METRO", "#ABC");
        Method addAdj = Itinerary.class.getDeclaredMethod("addingAdjencyList", StopEntry.class, StopEntry.class,
                float.class, int.class, int.class, Itinerary.TransportInfo.class);
        addAdj.setAccessible(true);
        addAdj.invoke(itinerary, s, s, 0f, 0, 0, info);
        // Now find
        StopEntry found = itinerary.findStopWithNameAndLine("StationX", "12");
        assertEquals(s, found);
    }

    @Test
    void finalStatetoFullPath_constructsListInOrder() throws Exception {
        // Build simple linked path: s1 -> s2 -> s3
        StopEntry s1 = new StopEntry("S1", 0, 0);
        StopEntry s2 = new StopEntry("S2", 0, 0);
        StopEntry s3 = new StopEntry("S3", 0, 0);
        Itinerary.TransportInfo info = new Itinerary.TransportInfo("", "MARCHE", "");
        Itinerary.PathState p1 = new Itinerary.PathState(s1, 0, 0, info, null, null, 0, 0, 0f);
        Itinerary.PathState p2 = new Itinerary.PathState(s2, 10, 0, info, p1, s1, 1, 0, 0f);
        Itinerary.PathState p3 = new Itinerary.PathState(s3, 20, 0, info, p2, s2, 1, 0, 0f);
        List<Itinerary.PathState> full = itinerary.finalStatetoFullPath(p3);
        assertEquals(List.of(p1, p2, p3), full);
    }

    @Test
    void computeSimilarityRatio_and_extractSegments_ignoreWalking() throws Exception {
        // Create two paths sharing a segment A->B on line1
        StopEntry A = new StopEntry("A", 0, 0);
        StopEntry B = new StopEntry("B", 0, 0);
        Itinerary.TransportInfo infoBus = new Itinerary.TransportInfo("L1", "BUS", "");
        Itinerary.TransportInfo infoWalk = new Itinerary.TransportInfo("", "MARCHE", "");
        // p1: A->B bus
        Itinerary.PathState pA = new Itinerary.PathState(A, 0, 0, infoWalk, null, null, 0, 0, 0f);
        Itinerary.PathState pB1 = new Itinerary.PathState(B, 60, 0, infoBus, pA, A, 1, 0, 0f);
        // p2: A->B bus then walk B->A
        Itinerary.PathState pB2 = new Itinerary.PathState(B, 60, 0, infoBus, pA, A, 1, 0, 0f);
        Itinerary.PathState pA2 = new Itinerary.PathState(A, 120, 0, infoWalk, pB2, B, 1, 0, 0f);
        // Call private static methods
        Method extractSegments = Itinerary.class.getDeclaredMethod("extractSegments", Itinerary.PathState.class);
        extractSegments.setAccessible(true);
        @SuppressWarnings("unchecked")
        Set<String> segs1 = (Set<String>) extractSegments.invoke(null, pB1);
        @SuppressWarnings("unchecked")
        Set<String> segs2 = (Set<String>) extractSegments.invoke(null, pA2);
        assertEquals(1, segs1.size());
        assertEquals(1, segs2.size());
        Method sim = Itinerary.class.getDeclaredMethod("computeSimilarityRatio", Itinerary.PathState.class,
                Itinerary.PathState.class);
        sim.setAccessible(true);
        double ratio = (double) sim.invoke(null, pB1, pA2);
        assertEquals(1.0, ratio);
    }

    @Test
    void hasBacktrackingLoop_detectsLoop() throws Exception {
        StopEntry A = new StopEntry("A", 0, 0);
        StopEntry B = new StopEntry("B", 0, 0);
        Itinerary.TransportInfo info = new Itinerary.TransportInfo("L", "TRAM", "");
        Itinerary.PathState p1 = new Itinerary.PathState(A, 0, 0, info, null, null, 0, 0, 0f);
        Itinerary.PathState p2 = new Itinerary.PathState(B, 60, 0, info, p1, A, 1, 0, 0f);
        Itinerary.PathState p3 = new Itinerary.PathState(A, 120, 0, info, p2, B, 1, 0, 0f);
        Method back = Itinerary.class.getDeclaredMethod("hasBacktrackingLoop", Itinerary.PathState.class);
        back.setAccessible(true);
        boolean loop = (boolean) back.invoke(itinerary, p3);
        assertTrue(loop);
    }

    @Test
    void approximateDistanceKeyScore_nonZeroForDifferentCoordinates() throws Exception {
        StopEntry A = new StopEntry("A", 0, 0);
        StopEntry B = new StopEntry("B", 0.01, 0.01);
        Method approx = Itinerary.class.getDeclaredMethod("approximateDistanceKeyScore", StopEntry.class,
                StopEntry.class);
        approx.setAccessible(true);
        int score = (int) approx.invoke(itinerary, A, B);
        assertTrue(score > 0);
    }

    @Test
    void findTopKDistinctPaths_simpleGraph_findsPath() {
        // Build simple graph: A->B
        StopEntry A = new StopEntry("A", 0, 0);
        StopEntry B = new StopEntry("B", 0, 0);
        Itinerary.TransportInfo info = new Itinerary.TransportInfo("L", "BUS", "");
        // adding A->B
        itinerary = new Itinerary();
        try {
            Method addAdj = Itinerary.class.getDeclaredMethod("addingAdjencyList", StopEntry.class, StopEntry.class,
                    float.class, int.class, int.class, Itinerary.TransportInfo.class);
            addAdj.setAccessible(true);
            addAdj.invoke(itinerary, A, B, 1.0f, 1, 0, info);
        } catch (Exception e) {
            fail(e);
        }
        List<Itinerary.PathState> paths = itinerary.findTopKDistinctPaths(A, B, 1);
        assertEquals(1, paths.size());
        assertEquals(B, paths.get(0).stop);
    }

    @Test
    void parseFile_buildsAdjacencyAndWalkingEdges() throws Exception {
        // 1) Préparer un fichier CSV minimal avec Start et End éloignés
        Path csv = tempDir.resolve("lines.csv");
        try (BufferedWriter writer = Files.newBufferedWriter(csv, StandardCharsets.UTF_8)) {
            // End à (1.0,1.0) => à plus de 0,4 km de Start(0,0), donc pas de marche
            writer.write("L1;X;Start;0.0,0.0;End;1.0,1.0;01:00;BUS;0.01;foo;color1");
            writer.newLine();
        }

        // 2) Exécuter parseFile sans filtre
        itinerary.parseFile(csv.toString(), "");

        // 3) Vérifier que deux stations distinctes ont été créées
        List<StopEntry> stops = itinerary.getAllStops();
        assertEquals(2, stops.size(), "Deux stations distinctes attendues");
        StopEntry start = stops.stream()
                .filter(s -> "Start".equals(s.lname))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Start manquante"));
        stops.stream()
                .filter(s -> "End".equals(s.lname))
                .findFirst()
                .orElseThrow(() -> new AssertionError("End manquante"));

        // 4) Vérifier l'arête BUS de Start vers End
        Map<String, String> linesAtStart = itinerary.getLineAtStop(start);
        assertEquals(1, linesAtStart.size(), "Une seule ligne de transport attendue");
        assertEquals("bus", linesAtStart.get("L1"), "La ligne L1 de type BUS doit exister");

        // 5) Vérifier qu’il n’y a PAS de connexion piétonne
        Field adjField = Itinerary.class.getDeclaredField("adjencyList");
        adjField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<StopEntry, List<Itinerary.Edge>> adj = (Map<StopEntry, List<Itinerary.Edge>>) adjField.get(itinerary);
        boolean hasWalk = adj.get(start).stream()
                .anyMatch(e -> "marche".equalsIgnoreCase(e.info.type));
        assertFalse(hasWalk, "Aucune connexion piétonne ne doit exister pour deux stations éloignées");
    }

    @Test
    void addPedestrianConnections_directInvocation_addsWalkingEdge() throws Exception {
        // Créer deux stations manuellement
        StopEntry s1 = new StopEntry("A", 48.0, 2.0);
        StopEntry s2 = new StopEntry("B", 48.0, 2.0);
        // Injecter dans le map stations
        Field stationsField = Itinerary.class.getDeclaredField("stations");
        stationsField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, StopEntry> stations = (Map<String, StopEntry>) stationsField.get(itinerary);
        stations.put(s1.lname, s1);
        stations.put(s2.lname, s2);

        // Remplacer finder par un stub qui renvoie toujours s2 pour s1
        Field finderField = Itinerary.class.getDeclaredField("finder");
        finderField.setAccessible(true);
        SpatialCoordinateFinder stubFinder = new SpatialCoordinateFinder() {
            @Override
            public List<StopEntry> getNearbyStops(double lat, double lon, double radiusKm) {
                // pour s1, on renvoie s2; sinon rien
                if (lat == 48.0 && lon == 2.0)
                    return List.of(s2);
                return List.of();
            }
        };
        finderField.set(itinerary, stubFinder);

        // Appeler le private addPedestrianConnections
        Method walkMeth = Itinerary.class.getDeclaredMethod("addPedestrianConnections", double.class, int.class);
        walkMeth.setAccessible(true);
        // distance max 1 km, speed 5 km/h
        walkMeth.invoke(itinerary, 1.0, 5);

        // Vérifier compteur aPiedCounter == 1
        Field counterField = Itinerary.class.getDeclaredField("aPiedCounter");
        counterField.setAccessible(true);
        int count = (int) counterField.get(itinerary);
        assertEquals(1, count, "addPedestrianConnections doit incrémenter aPiedCounter une fois");

        // Vérifier ajout d'une edge MARCHE de s1 vers s2
        Field adjField = Itinerary.class.getDeclaredField("adjencyList");
        adjField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<StopEntry, List<Itinerary.Edge>> adj = (Map<StopEntry, List<Itinerary.Edge>>) adjField.get(itinerary);
        assertTrue(adj.containsKey(s1), "adjencyList doit contenir s1 en clé");
        boolean found = adj.get(s1).stream()
                .anyMatch(e -> e.destination.equals(s2) && "MARCHE".equalsIgnoreCase(e.info.type));
        assertTrue(found, "Une edge MARCHE de A vers B doit être présente");
    }

}
