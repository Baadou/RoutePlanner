package fr.u_paris.gla.tuktuk.idfm;

import java.util.List;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.Response;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.ws.rs.core.MediaType;

public class OpenRouteService {

    private static final String API_KEY = "5b3ce3597851110001cf624838efe7e707644f92b370438b6d4bc2e0"; //la clé de MASSET Mael -> https://api.openrouteservice.org/
    private static final String API_URL = "https://api.openrouteservice.org/v2/directions/";
    private static final String PROFILE = "foot-walking"; //driving-car driving-hgv cycling-regular cycling-mountain cycling-road foot-walking foot-hiking wheelchair
    //static String startLon = "2.3791547";
    //static String startLat = "48.8292637";
    //static String endLon = "2.3787655";
    //static String endLat = "48.827071";
    //static String completeURL = apiURL + profile + "?api_key=" + apiKey + "&start=" + startLon + "," + startLat + "&end=" + endLon + "," + endLat;



    /** 
     * Calculates the shortest foot walking path between two points
     * @param startLon The longitude of the starting point
     * @param startLat The latitude of the starting point
     * @param endLon The longitude of the ending point
     * @param endLat The latitude of the ending point
     * @return A JSON of the path in the String format
    */
    public static String getWalkingPathFromCoordinates(String startLon, String startLat, String endLon, String endLat) {
        String completeURL = API_URL + PROFILE + "?api_key=" + API_KEY + "&start=" + startLon + "," + startLat + "&end=" + endLon + "," + endLat;
        Client client = ClientBuilder.newClient();
        Response response = client.target(completeURL)
        .request(MediaType.TEXT_PLAIN_TYPE)
        .header("Accept", "application/json, application/geo+json, application/gpx+xml, img/png; charset=utf-8")
        .get();
        return response.readEntity(String.class);
    }


    /**
     * Trouve la station la plus proche d'un point donné
     * 
     * @param stops List of all stops
     * @param latitude
     * @param longitude
     * @return the closest station
     */
    public static StopEntry findNearestStop(List<StopEntry> stops, double latitude, double longitude) {
        UnidentifiedStopEntry tempPoint = new UnidentifiedStopEntry(longitude, latitude);

        // Ajoute toutes les stations comme candidates
        for (StopEntry stop : stops) {
            tempPoint.addCandidate(stop);
        }

        // Trouve la station la plus proche
        StopEntry nearestStop = tempPoint.resolve();
        return nearestStop;
    }


    /**
     * Returns the closest station to a starting point among a list of coordinates (corresponding to the stations) 
     * @param startLon The longitude of the starting point
     * @param startLat The latitude of the starting point
     * @param stations An array of strings containing the coordinates of the stations
     * @return a string of the coordinates of the closest station
     */
    public static String getClosestStationFromStartingPoint(String startLon, String startLat, String[] stations) {
        String closestStation = "";
        double distanceMin = Double.MAX_VALUE;

        for (String station : stations){
            String[] stationCoordinates = station.split(","); // splitting the coordinates into longitude and latitude in an array
            double stationLon = Double.parseDouble(stationCoordinates[0]);
            double stationLat = Double.parseDouble(stationCoordinates[1]);
    
            String responseString = getWalkingPathFromCoordinates(startLon, startLat, Double.toString(stationLon), Double.toString(stationLat));
            JsonObject json = JsonParser.parseString(responseString).getAsJsonObject();
    
            if (json.has("features") && json.get("features").isJsonArray() && json.get("features").getAsJsonArray().size() > 0) {
                JsonObject features = json.get("features").getAsJsonArray().get(0).getAsJsonObject();
                if (features.has("properties")) {
                    JsonObject properties = features.get("properties").getAsJsonObject();
                    if (properties.has("summary")) {
                        JsonObject summary = properties.get("summary").getAsJsonObject();
                        if (summary.has("distance")) {
                            String distance = summary.get("distance").getAsString();
                            //System.out.println(distance);
    
                            if (Double.parseDouble(distance) < distanceMin) {
                                distanceMin = Double.parseDouble(distance);
                                closestStation = station;
                            }
                        }
                    }
                }
            } else {
                System.err.println("Error : Invalid JSON structure");
            }
        }
        return closestStation;
    }
    

    public static void main(String[] args) throws Exception {

        /*Client client = ClientBuilder.newClient();
        Response response = client.target(completeURL)
        .request(MediaType.TEXT_PLAIN_TYPE)
        .header("Accept", "application/json, application/geo+json, application/gpx+xml, img/png; charset=utf-8")
        .get();

        System.out.println("status: " + response.getStatus());
        System.out.println("headers: " + response.getHeaders());
        System.out.println("");
        String responseString = response.readEntity(String.class);*/
     

        /* 
        String responseString = getWalkingPathFromCoordinates("2.3791547","48.8292637","2.3787655","48.827071");
        System.out.println("body:" + responseString);
        JsonObject json = JsonParser.parseString(responseString).getAsJsonObject();
        JsonObject features = json.get("features").getAsJsonArray().get(0).getAsJsonObject();
        JsonObject properties = features.get("properties").getAsJsonObject();
        JsonObject summary = properties.get("summary").getAsJsonObject();
        String distance = summary.get("distance").getAsString();
        System.out.println(distance);
        */

       // String[] stations = {"2.3787655,48.827071", "2.3787655,48.827081", "2.3787655,48.827091"};
       // String closestStation = getClosestStationFromStartingPoint("2.3791547","48.8292637",stations);
       // System.out.println(closestStation);

        IDFMNetworkExtractor.extractIDFM("IDMNetwork.csv");

        List<StopEntry> stops = IDFMNetworkExtractor.getAllStops();
        // String[] stations = { "2.3787655,48.827071", "2.3787655,48.827081",
        // "2.3787655,48.827091" };
        StopEntry closestStation = findNearestStop(stops, 2.45, 48.8292637);
        // String closestStation = getClosestStationFromStartingPoint("2.3791547",
        // "48.8292637", stations);
        System.out.println(closestStation);
    }
}
