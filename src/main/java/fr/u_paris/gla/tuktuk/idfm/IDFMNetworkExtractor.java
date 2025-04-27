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
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.u_paris.gla.tuktuk.utils.CSVTools;
import fr.u_paris.gla.tuktuk.utils.GPS;
import javassist.bytecode.stackmap.TypeData.UninitThis;

import java.util.AbstractMap;
public class IDFMNetworkExtractor {

    private static final Logger LOGGER = Logger.getLogger(IDFMNetworkExtractor.class.getName());

    private static final String TRACE_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/traces-des-lignes-de-transport-en-commun-idfm/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String STOPS_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/arrets-lignes/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";

    private static final int IDFM_TRACE_ID_INDEX = 0;
    private static final int IDFM_TRACE_SNAME_INDEX = 1;
    private static final int IDFM_TRACE_SHAPE_INDEX = 6;
    private static final int IDFM_TRACE_TYPE = 3;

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
    	System.out.println("extractIDM");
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

        cleanTraces(traces,stops);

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
    
    
    //public void remplir_stations_absentes()
    
    
    private static Map.Entry<Integer,Integer> findClosestByLat(List<StopEntry> stops, StopEntry targetstop) {
        int low = 0;
        int high = stops.size() -1;
        StopEntry closest = null;
        double bestDistance = Double.MAX_VALUE;

        while (low <= high) {
            int mid = (low + high) / 2;

            StopEntry midStop = stops.get(mid);
            if(midStop.equals(targetstop))  return new AbstractMap.SimpleEntry<Double, StopEntry>(Double.valueOf(0.),midStop);

            StopEntry precStop=null,nextStop=null;
           //double distancemidtotg=Double.MAX_VALUE,distanceprectotg=Double.MAX_VALUE,distancenexttotg=Double.MAX_VALUE;
            
            /*if(mid-1>=0) {
            	precStop=stops.get(mid-1);
            	distanceprectotg=GPS.distance(precStop.latitude,precStop.longitude , targetstop.latitude,targetstop.longitude );
            }
            if(mid+1<stops.size()) {
            	nextStop=stops.get(mid+1);
            	distancenexttotg=GPS.distance(nextStop.latitude,nextStop.longitude , targetstop.latitude,targetstop.longitude );
            }*/
            

            //distancemidtotg = GPS.distance(midStop.latitude,midStop.longitude , targetstop.latitude,targetstop.longitude );
            double distance=GPS.distance(midStop.latitude,midStop.longitude , targetstop.latitude,targetstop.longitude );
            //double mindistance=Math.min(distancemidtotg, Math.min(distancenexttotg, distanceprectotg));
            if(distance < bestDistance) bestDistance=distance;
            if (distance < 0.25) {
               
            }else {
            	
            }
            
            
            
        }

        return new AbstractMap.SimpleEntry<Double, StopEntry>(Double.valueOf(bestDistance),closest);
    }
 

    private static void cleanTraces(Map<String, TraceEntry> traces , List<StopEntry> knownstops) {
        Set<String> toRemove = new HashSet<>();
        Map<String, TraceEntry> toReclean=new  HashMap<>();
        List<StopEntry> allunknowns=new ArrayList<>();
    	for (Entry<String, TraceEntry> traceEntry : traces.entrySet()) {
    		Optional<StopEntry> unknown=cleanLine(traceEntry.getValue().getPaths());
			if (unknown.isPresent()) {
                allunknowns.add(unknown.get());
                toReclean.put(traceEntry.getKey(),traceEntry.getValue());
            }
			
        }
    	knownstops.sort(null);
    	for(StopEntry unknown : allunknowns) {
    		Map.Entry<Double, StopEntry> closest=findClosest(knownstops,unknown);
    		double distance=closest.getKey();
    		StopEntry stop=closest.getValue();
    		if(distance < QUARTER_KILOMETER) {
    			System.out.println("trouvé");
    			System.out.println(distance);
    			System.out.println("found station" +stop);
    			System.out.println("unknow stop " +unknown.longitude+","+unknown.latitude);
    			
    			if( unknown instanceof UnidentifiedStopEntry unidentified ) {
    				unidentified.addCandidate(closest.getValue());
    			}
    			
    		}else {
    			System.out.println("non trouvé");
    			System.out.println(distance);
    			System.out.println("found station" +stop);
    			System.out.println("unknow stop " +unknown.longitude+","+unknown.latitude);
    		}
    		
    	}
    	
    	for (Entry<String, TraceEntry> traceEntry : toReclean.entrySet()) {
    		Optional<StopEntry> unknown=cleanLine(traceEntry.getValue().getPaths());
			if ( unknown.isPresent()) {
		    	LOGGER.severe(() -> MessageFormat.format("Missing stop for line {0}. Line will be removed",traceEntry.getValue().lname));
		    	toRemove.add(traceEntry.getKey());
            }
			
        }
    	
    	toRemove.forEach(traces::remove);
        UnidentifiedStopEntry.cleanFactory();

    }
    
   

    private static Optional<StopEntry> cleanLine(List<Path> list) {
        for (Path path : list) {
            for (int i=0;i<path.getSize();i++) {
                if (path.getStop(i) instanceof UnidentifiedStopEntry unidentified) {
                    StopEntry resolved = unidentified.resolve();
                    if (resolved == null) {
                    	return Optional.of(unidentified);
                    }
                    path.setStop(i, resolved);
                }
            }
        }
        return Optional.empty();
    }
    
    private static void addStop(String[] line, Map<String, TraceEntry> traces, List<StopEntry> stops) {
        StopEntry entry = new StopEntry(line[IDFM_STOPS_NAME_INDEX], Double.parseDouble(line[IDFM_STOPS_LON_INDEX]),
                Double.parseDouble(line[IDFM_STOPS_LAT_INDEX]));
        
        String rid = line[IDFM_STOPS_RID_INDEX];
        traces.computeIfPresent(rid, (k, trace) -> addCandidate(trace, entry));
        stops.add(entry);
    }

    private static TraceEntry addCandidate(TraceEntry trace, StopEntry entry) {
      
    	trace.getPaths().forEach(path ->
        		path.iterator().forEachRemaining(unknown ->addCandidate(unknown, entry)));
       
        return trace;
    }
    
    private static void addCandidate(StopEntry unknown, StopEntry entry) {
       
    	if (unknown instanceof UnidentifiedStopEntry unidentified) {
    		if ( GPS.distance(entry.latitude, entry.longitude, unidentified.latitude,
    				unidentified.longitude)< QUARTER_KILOMETER) {
    			unidentified.addCandidate(entry);
                       
            }
        }
            
   }

    /**
     * Adds lines to traces
     * @param line The lines
     * @param traces The traces
     */
    private static void addLine(String[] line, Map<String, TraceEntry> traces) {
        TraceEntry entry = new TraceEntry(line[IDFM_TRACE_SNAME_INDEX], line[IDFM_TRACE_TYPE]);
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
                    stopsPath.add(UnidentifiedStopEntry.createuidentified(coord.getDouble(0), coord.getDouble(1)));
                }
                all.add(stopsPath);
            }
        } catch (JSONException e) {
            LOGGER.log(Level.FINE, e, () -> MessageFormat.format("Invalid json element {0}", pathsJSON));
        }
        return all;
    }
}