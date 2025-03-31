/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

//import org.apache.commons.lang3.ObjectUtils.Null;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.u_paris.gla.tuktuk.utils.CSVTools;
import fr.u_paris.gla.tuktuk.utils.GPS;

/**
 * Code of an extractor for the data from IDF mobilite.
 * 
 * @author Emmanuel Bigeon
 */
public class IDFMNetworkExtractor {

    /** The logger for information on the process */
    private static final Logger LOGGER = Logger
            .getLogger(IDFMNetworkExtractor.class.getName());

    // IDF mobilite API URLs
    private static final String TRACE_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/traces-des-lignes-de-transport-en-commun-idfm/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String STOPS_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/arrets-lignes/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";

    // IDF mobilite csv formats
    private static final int IDFM_TRACE_ID_INDEX = 0;
    private static final int IDFM_TRACE_SNAME_INDEX = 1;
    private static final int IDFM_TRACE_SHAPE_INDEX = 6;
    private static final int IDFM_TRACE_TYPE=3;

    private static final int IDFM_STOPS_RID_INDEX = 0;
    private static final int IDFM_STOPS_NAME_INDEX = 3;
    private static final int IDFM_STOPS_LON_INDEX = 4;
    private static final int IDFM_STOPS_LAT_INDEX = 5;
    // private static final int DFM_STOP_ROUTE_INDEX=7;

    // Magically chosen values
    /** A number of stops on each line */
    private static final int GUESS_STOPS_BY_LINE = 5;

    // Well named constants
    private static final double QUARTER_KILOMETER = .25;


    // instance of NETWORK has been constructed

    private static Map<String,TraceEntry> network=null;
    private static List<StopEntry> stops=null;
    

    /** Main entry point for the extractor of IDF mobilite data into a network as
     * defined by this application.
     * 
     * @param args the arguments (expected one for the destination file) */




    /**
     * Main entry point for the extractor of IDF mobilite data into a network as
     * defined by this application.
     * 
     * @param args the arguments (expected one for the destination file)
     */

    /**
     * Reads files and extracts trace entries indexed by their traceID.
     * 
     * @param destination , filename where all line data will be saved
     * @return traces A Map<String,TraceEntry> where each trace is indexed by its
     *         traceID
     * 
     */
   public static Map<String,TraceEntry> extractIDFM(String destination){

        if(network!=null){
            return network;
        }
   

        Map<String, TraceEntry> traces = new HashMap<>();
        try {
            try {
                CSVTools.readCSVFromURL(TRACE_FILE_URL,
                        (String[] line) -> addLine(line, traces));
            } catch (URISyntaxException e) {
                LOGGER.log(Level.SEVERE, "Invalid URL syntax", e);
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error while reading the line paths", e);
        }

        stops = new ArrayList<>(traces.size() * GUESS_STOPS_BY_LINE);
        try {
            try {
                CSVTools.readCSVFromURL(STOPS_FILE_URL,
                        (String[] line) -> addStop(line, traces, stops));
            } catch (URISyntaxException e) {
                LOGGER.log(Level.SEVERE, "Invalid URL syntax", e);
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error while reading the stops", e);
        }

        cleanTraces(traces);


        for(TraceEntry l:traces.values()){
            l.fillHoraire();
        }
        

        

        CSVStreamProvider provider = new CSVStreamProvider(traces.values().iterator());

        try {
            CSVTools.writeCSVToFile(destination, Stream.iterate(provider.next(),
                    t -> provider.hasNext(), t -> provider.next()));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, e,
                    () -> MessageFormat.format("Could not write in file {0}", destination));
        }

        for(int i=0;i<traces.size();i++){
            for(TraceEntry trace : traces.values()){
                trace.fillHoraire();

            }
        }

        network=traces;

        return traces;

    }

    /**
     * Get all stops
     * 
     * @return a list of all stops
     */
    public static List<StopEntry> getAllStops() {
        return new ArrayList<>(stops); // return a copy for safety
    }

    /**
     * Remove all unidentified stop entries from all lines
     * 
     * @param traces A Map where each trace entries is indexed by it traceID
     * @param void
     */
    private static void cleanTraces(Map<String, TraceEntry> traces) {
        Set<String> toRemove = new HashSet<>();
        for (Entry<String, TraceEntry> traceEntry : traces.entrySet()) {
            TraceEntry trace = traceEntry.getValue();
            if (!cleanLine(trace.getPaths())) {
                LOGGER.severe(() -> MessageFormat.format(
                        "Missing stop for line {0}. Line will be removed", trace.lname));
                toRemove.add(traceEntry.getKey());
            }
        }

        for (String string : toRemove) {
            traces.remove(string);
        }
    }

    /**
     * Remove all unidentified stop from a line
     * 
     * @param stops a List<List<StopEntry>> , paths of a lines
     * @return true if all unidentified stop are remove from the line
     *         else false
     */
    private static boolean cleanLine(List<List<StopEntry>> stops) {
        for (List<StopEntry> path : stops) {
            for (int i = 0; i < path.size(); i++) {
                StopEntry stop = path.get(i);
                if (!(stop instanceof UnidentifiedStopEntry)) {
                    continue;
                }
                UnidentifiedStopEntry unidentified = (UnidentifiedStopEntry) stop;
                StopEntry stopResolution = unidentified.resolve();
                if (stopResolution == null) {
                    return false;
                }
                path.set(i, stopResolution);
            }
        }
        return true;
    }

    /**
     *  Add a stop to stop list and to the candidate list of all unidentified stop in each trace entry if there coordination is close
     * @param line , a line of CSV data
     * @param traces , all trace entries of the idfm Network
     * @param stops, a list of all known stops
     * @return void
     */

    private static void addStop(String[] line, Map<String, TraceEntry> traces,
            List<StopEntry> stops) {

        StopEntry entry = new StopEntry(line[IDFM_STOPS_NAME_INDEX],
                Double.parseDouble(line[IDFM_STOPS_LON_INDEX]),
                Double.parseDouble(line[IDFM_STOPS_LAT_INDEX]));
        String rid = line[IDFM_STOPS_RID_INDEX];

        traces.computeIfPresent(rid,
                (String k, TraceEntry trace) -> addCandidate(trace, entry));
        stops.add(entry);
    }

    private static void addLine(String[] line, Map<String, TraceEntry> traces) {
        TraceEntry entry = new TraceEntry(line[IDFM_TRACE_SNAME_INDEX],line[IDFM_TRACE_TYPE]);
        List<List<StopEntry>> buildPaths = buildPaths(line[IDFM_TRACE_SHAPE_INDEX]);

        for (List<StopEntry> t : buildPaths) {
            entry.addPath(t);
        }

        if (buildPaths.isEmpty()) {
            LOGGER.severe(() -> MessageFormat.format(
                    "Line {0} has no provided itinerary and was ignored", entry.lname));
        } else {
            traces.put(line[IDFM_TRACE_ID_INDEX], entry);
        }
    }

    /**
     * add a stop to list candidate of each unidentified stop in each paths of the
     * line trace
     * 
     * @param trace line
     * @param entry a stop
     * @return modified trace
     * 
     */

    private static TraceEntry addCandidate(TraceEntry trace, StopEntry entry) {
        for (List<StopEntry> path : trace.getPaths()) {
            for (StopEntry stopEntry : path) {
                if ( (stopEntry instanceof UnidentifiedStopEntry unidentified) ) {

                    if(GPS.distance(entry.latitude, entry.longitude,
                    stopEntry.latitude,
                    stopEntry.longitude) < QUARTER_KILOMETER){
                        unidentified.addCandidate(entry);

                    }
                }
            }
        }
        return trace;
    }

    /**
     * 
     * @param pathsJSON
     * @return
     * 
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
                    JSONArray coordinates = path.getJSONArray(j);

                    StopEntry entry = new UnidentifiedStopEntry(coordinates.getDouble(0),
                            coordinates.getDouble(1));

                    stopsPath.add(entry);
                }

                all.add(stopsPath);
            }
        } catch (JSONException e) {
            // Ignoring invalid element!
            LOGGER.log(Level.FINE, e,
                    () -> MessageFormat.format("Invalid json element {0}", pathsJSON)); //$NON-NLS-1$
        }

        return all;
    }
}
