package fr.u_paris.gla.tuktuk.idfm;

import java.io.IOException;
import java.text.MessageFormat;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.u_paris.gla.tuktuk.utils.CSVTools;
import fr.u_paris.gla.tuktuk.utils.GPS;

public class IDFMNetworkExtractor {

    private static final Logger LOGGER = Logger.getLogger(IDFMNetworkExtractor.class.getName());

    private static final String TRACE_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/traces-des-lignes-de-transport-en-commun-idfm/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String STOPS_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/arrets-lignes/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";

    private static final int IDFM_TRACE_ID_INDEX = 0;
    private static final int IDFM_TRACE_SNAME_INDEX = 1;
    private static final int IDFM_TRACE_SHAPE_INDEX = 6;
    private static final int IDFM_TRACE_TYPE = 3;
    private static final int IDFM_TRACE_COLOR_INDEX = 4;

    private static final int IDFM_STOPS_RID_INDEX = 0;
    private static final int IDFM_STOPS_NAME_INDEX = 3;
    private static final int IDFM_STOPS_LON_INDEX = 4;
    private static final int IDFM_STOPS_LAT_INDEX = 5;

    private static final int GUESS_STOPS_BY_LINE = 5;
    private static final double QUARTER_KILOMETER = .25;

    /**
     * Extract trace and stops in IDF from iledefrance-mobilites
     * @param destination The CSV's path
     */
    public static void extractIDFM(String destination) {
        Map<String, TraceEntry> traces = new HashMap<>();
        List<StopEntry> stops = new ArrayList<>(GUESS_STOPS_BY_LINE);

        try {
            CSVTools.readCSVFromURL(TRACE_FILE_URL, line -> addLine(line, traces));
        } catch (IOException | URISyntaxException e) {
            LOGGER.log(Level.SEVERE, "Erreur lecture des lignes", e);
        }

        try {
            CSVTools.readCSVFromURL(STOPS_FILE_URL, line -> addStop(line, traces, stops));
        } catch (IOException | URISyntaxException e) {
            LOGGER.log(Level.SEVERE, "Erreur lecture des arrêts", e);
        }

        cleanTraces(traces);

        for (TraceEntry l : traces.values()) {
            l.fillHoraire();
        }

        CSVStreamProvider provider = new CSVStreamProvider(traces.values().iterator());
        try {
            CSVTools.writeCSVToFile(destination,
                    Stream.iterate(provider.next(), t -> provider.hasNext(), t -> provider.next()));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, e, () -> MessageFormat.format("Could not write in file {0}", destination));
        }
    }

    private static void cleanTraces(Map<String, TraceEntry> traces) {
        Set<String> toRemove = new HashSet<>();
        for (Entry<String, TraceEntry> traceEntry : traces.entrySet()) {
            if (!cleanLine(traceEntry.getValue().getPaths())) {
                LOGGER.severe(() -> MessageFormat.format("Missing stop for line {0}. Line will be removed",
                        traceEntry.getValue().lname));
                toRemove.add(traceEntry.getKey());
            }
        }
        toRemove.forEach(traces::remove);
    }

    private static boolean cleanLine(List<List<StopEntry>> paths) {
        for (List<StopEntry> path : paths) {
            for (int i = 0; i < path.size(); i++) {
                if (path.get(i) instanceof UnidentifiedStopEntry unidentified) {
                    StopEntry resolved = unidentified.resolve();
                    if (resolved == null)
                        return false;
                    path.set(i, resolved);
                }
            }
        }
        return true;
    }

    private static void addStop(String[] line, Map<String, TraceEntry> traces, List<StopEntry> stops) {
        StopEntry entry = new StopEntry(line[IDFM_STOPS_NAME_INDEX], Double.parseDouble(line[IDFM_STOPS_LON_INDEX]),
                Double.parseDouble(line[IDFM_STOPS_LAT_INDEX]));
        String rid = line[IDFM_STOPS_RID_INDEX];
        traces.computeIfPresent(rid, (k, trace) -> addCandidate(trace, entry));
        stops.add(entry);
    }

    private static TraceEntry addCandidate(TraceEntry trace, StopEntry entry) {
        for (List<StopEntry> path : trace.getPaths()) {
            for (StopEntry stop : path) {
                if (stop instanceof UnidentifiedStopEntry unidentified) {
                    if (GPS.distance(entry.latitude, entry.longitude, stop.latitude,
                            stop.longitude) < QUARTER_KILOMETER) {
                        unidentified.addCandidate(entry);
                    }
                }
            }
        }
        return trace;
    }

    /**
     * Adds lines to traces
     * @param line The lines
     * @param traces The traces
     */
    private static void addLine(String[] line, Map<String, TraceEntry> traces) {
        TraceEntry entry = new TraceEntry(line[IDFM_TRACE_SNAME_INDEX], line[IDFM_TRACE_TYPE], line[IDFM_TRACE_COLOR_INDEX]);
        List<List<StopEntry>> paths = buildPaths(line[IDFM_TRACE_SHAPE_INDEX]);
        paths.forEach(entry::addPath);
        if (!paths.isEmpty())
            traces.put(line[IDFM_TRACE_ID_INDEX], entry);
    }

    /**
     * Builds a path from a JSON
     * @param pathsJSON The JSON in the String format
     * @return
     */
    private static List<List<StopEntry>> buildPaths(String pathsJSON) {
        List<List<StopEntry>> all = new ArrayList<>();
        try {
            JSONObject json = new JSONObject(pathsJSON);
            JSONArray paths = json.getJSONArray("coordinates");
            for (int i = 0; i < paths.length(); i++) {
                JSONArray path = paths.getJSONArray(i);
                List<StopEntry> stopsPath = new ArrayList<>();
                for (int j = 0; j < path.length(); j++) {
                    JSONArray coord = path.getJSONArray(j);
                    stopsPath.add(new UnidentifiedStopEntry(coord.getDouble(0), coord.getDouble(1)));
                }
                all.add(stopsPath);
            }
        } catch (JSONException e) {
            LOGGER.log(Level.FINE, e, () -> MessageFormat.format("Invalid json element {0}", pathsJSON));
        }
        return all;
    }
}