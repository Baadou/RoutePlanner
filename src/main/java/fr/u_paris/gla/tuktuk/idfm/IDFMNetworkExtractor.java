package fr.u_paris.gla.tuktuk.idfm;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.u_paris.gla.tuktuk.utils.CSVTools;
import fr.u_paris.gla.tuktuk.utils.GPS;

/**
 * Code of an extractor for the data from IDF Mobilité.
 * 
 * @author Emmanuel Bigeon
 */
public class IDFMNetworkExtractor {

    /** The logger for information on the process */
    private static final Logger LOGGER = Logger.getLogger(IDFMNetworkExtractor.class.getName());

    // IDF Mobilité API URLs
    private static final String TRACE_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/traces-des-lignes-de-transport-en-commun-idfm/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String STOPS_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/arrets-lignes/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";

    // IDF Mobilité CSV formats
    private static final int IDFM_TRACE_ID_INDEX = 0;
    private static final int IDFM_TRACE_SNAME_INDEX = 1;
    private static final int IDFM_TRACE_SHAPE_INDEX = 6;

    private static final int IDFM_STOPS_RID_INDEX = 0;
    private static final int IDFM_STOPS_NAME_INDEX = 3;
    private static final int IDFM_STOPS_LON_INDEX = 4;
    private static final int IDFM_STOPS_LAT_INDEX = 5;

    // Magically chosen values
    private static final double QUARTER_KILOMETER = 0.25;

    /**
     * Main entry point for extracting IDF Mobilité data into a network.
     * 
     * @param args arguments (expected one for the destination file)
     */
    public static void main(String[] args) {
        String destination = "test.txt";

        Map<String, TraceEntry> traces = new HashMap<>();
        try {
            CSVTools.readCSVFromURL(TRACE_FILE_URL, (String[] line) -> addLine(line, traces));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error while reading the line paths", e);
        }

        List<StopEntry> stops = new ArrayList<>();
        try {
            CSVTools.readCSVFromURL(STOPS_FILE_URL, (String[] line) -> addStop(line, traces, stops));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error while reading the stops", e);
        }

        cleanTraces(traces);

        for (TraceEntry t : traces.values()) {
            System.out.println(t);
        }

        CSVStreamProvider provider = new CSVStreamProvider(traces.values().iterator());

        try {
            CSVTools.writeCSVToFile(destination,
                    Stream.iterate(provider.next(), t -> provider.hasNext(), t -> provider.next()));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, e, () -> MessageFormat.format("Could not write in file {0}", destination));
        }
    }

    /** Supprime les lignes qui ne peuvent pas être résolues */
    private static void cleanTraces(Map<String, TraceEntry> traces) {
        Set<String> toRemove = new HashSet<>();
        for (Map.Entry<String, TraceEntry> traceEntry : traces.entrySet()) {
            TraceEntry trace = traceEntry.getValue();
            if (trace.getPaths() == null || trace.getPaths().isEmpty() || !cleanLine(trace.getPaths())) {
                LOGGER.severe(
                        () -> MessageFormat.format("Missing stop for line {0}. Line will be removed", trace.lname));
                toRemove.add(traceEntry.getKey());
            }
        }
        toRemove.forEach(traces::remove);
    }

    /** Nettoie une ligne en remplaçant les arrêts non identifiés */
    private static boolean cleanLine(List<Edge> edges) {
        boolean allResolved = true;
        for (Edge edge : edges) {
            if (edge.from instanceof UnidentifiedStopEntry) {
                StopEntry resolved = ((UnidentifiedStopEntry) edge.from).resolve();
                if (resolved != null) {
                    edge.from = resolved;
                } else {
                    allResolved = false;
                }
            }
            if (edge.to instanceof UnidentifiedStopEntry) {
                StopEntry resolved = ((UnidentifiedStopEntry) edge.to).resolve();
                if (resolved != null) {
                    edge.to = resolved;
                } else {
                    allResolved = false;
                }
            }
        }
        return allResolved;
    }

    /** Ajoute un arrêt à une ligne */
    private static void addStop(String[] line, Map<String, TraceEntry> traces, List<StopEntry> stops) {
        StopEntry entry = new StopEntry(line[IDFM_STOPS_NAME_INDEX],
                Double.parseDouble(line[IDFM_STOPS_LON_INDEX]),
                Double.parseDouble(line[IDFM_STOPS_LAT_INDEX]));
        String rid = line[IDFM_STOPS_RID_INDEX];

        traces.computeIfPresent(rid, (String k, TraceEntry trace) -> addCandidate(trace, entry));
        stops.add(entry);
    }

    /** Ajoute une ligne de transport */
    private static void addLine(String[] line, Map<String, TraceEntry> traces) {
        TraceEntry entry = new TraceEntry(line[IDFM_TRACE_SNAME_INDEX]);
        List<Edge> builtPaths = buildPaths(line[IDFM_TRACE_SHAPE_INDEX]);
        entry.getPaths().addAll(builtPaths);
        if (builtPaths.isEmpty()) {
            LOGGER.severe(
                    () -> MessageFormat.format("Line {0} has no provided itinerary and was ignored", entry.lname));
        } else {
            traces.put(line[IDFM_TRACE_ID_INDEX], entry);
        }
    }

    /** Ajoute une correspondance pour un arrêt */
    private static TraceEntry addCandidate(TraceEntry trace, StopEntry entry) {
        for (Edge edge : trace.getPaths()) {
            boolean updated = false;

            if (edge.from instanceof UnidentifiedStopEntry unidentifiedFrom) {
                double distFrom = GPS.distance(entry.latitude, entry.longitude, edge.from.latitude,
                        edge.from.longitude);
                if (distFrom < QUARTER_KILOMETER) {
                    unidentifiedFrom.addCandidate(entry);
                    updated = true;
                }
            }

            if (edge.to instanceof UnidentifiedStopEntry unidentifiedTo) {
                double distTo = GPS.distance(entry.latitude, entry.longitude, edge.to.latitude, edge.to.longitude);
                if (distTo < QUARTER_KILOMETER) {
                    unidentifiedTo.addCandidate(entry);
                    updated = true;
                }
            }

            if (updated)
                LOGGER.info("Updated candidate for " + entry.lname);
        }
        return trace;
    }

    /** Construit les chemins sous forme d'`Edge` */
    private static List<Edge> buildPaths(String pathsJSON) {
        List<Edge> edges = new ArrayList<>();

        try {
            JSONObject jsonObject = new JSONObject(pathsJSON);
            JSONArray paths = jsonObject.getJSONArray("coordinates");

            for (int i = 0; i < paths.length(); i++) {
                JSONArray path = paths.getJSONArray(i);
                StopEntry previous = null;

                for (int j = 0; j < path.length(); j++) {
                    JSONArray coordinates = path.getJSONArray(j);
                    StopEntry current = new UnidentifiedStopEntry(coordinates.getDouble(0), coordinates.getDouble(1));

                    if (previous != null) {
                        double distance = GPS.distance(previous.latitude, previous.longitude, current.latitude,
                                current.longitude);
                        int minutes = (int) ((distance / 5) * 60);
                        int seconds = (int) ((distance / 5) * 3600) % 60;
                        edges.add(new Edge(previous, current, distance, minutes, seconds));
                    }
                    previous = current;
                }
            }
        } catch (JSONException e) {
            LOGGER.log(Level.SEVERE, "Unexpected JSON structure from IDFM data", e);
        }

        return edges;
    }
}
