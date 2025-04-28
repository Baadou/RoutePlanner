package fr.u_paris.gla.tuktuk.idfm;

import java.util.List;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

public class OpenRouteService {

    private static final String API_KEY = "5b3ce3597851110001cf624838efe7e707644f92b370438b6d4bc2e0"; // la clé de
                                                                                                      // MASSET Mael ->
                                                                                                      // https://api.openrouteservice.org/
    private static final String API_URL = "https://api.openrouteservice.org/v2/directions/";
    private static final String PROFILE = "foot-walking"; // driving-car driving-hgv cycling-regular cycling-mountain
                                                          // cycling-road foot-walking foot-hiking wheelchair
    // static String startLon = "2.3791547";
    // static String startLat = "48.8292637";
    // static String endLon = "2.3787655";
    // static String endLat = "48.827071";
    // static String completeURL = apiURL + profile + "?api_key=" + apiKey +
    // "&start=" + startLon + "," + startLat + "&end=" + endLon + "," + endLat;

    /**
     * Calculates the shortest foot walking path between two points
     * 
     * @param startLon The longitude of the starting point
     * @param startLat The latitude of the starting point
     * @param endLon   The longitude of the ending point
     * @param endLat   The latitude of the ending point
     * @return A JSON of the path in the String format
     */
    public static String getWalkingPathFromCoordinates(String startLat, String startLon, String endLat, String endLon) {
        String completeURL = API_URL + PROFILE + "?api_key=" + API_KEY + "&start=" + startLon + "," + startLat + "&end="
                + endLon + "," + endLat;
        Client client = ClientBuilder.newClient();
        Response response = client.target(completeURL)
                .request(MediaType.TEXT_PLAIN_TYPE)
                .header("Accept", "application/json, application/geo+json, application/gpx+xml, img/png; charset=utf-8")
                .get();
        return response.readEntity(String.class);
    }

    /**
     * Finds the nearest station to a given point in the list of stations
     * 
     * @param stops     List of all stops
     * @param latitude
     * @param longitude
     * @return the closest station
     */
    public static StopEntry findNearestStop(List<StopEntry> stops, double latitude, double longitude) {
        UnidentifiedStopEntry tempPoint = UnidentifiedStopEntry.createuidentified(latitude, longitude);

        // Ajoute toutes les stations comme candidates
        for (StopEntry stop : stops) {
            tempPoint.addCandidate(stop);
        }
        System.out.printf("tempsPoint : %s (%f, %f)\n", tempPoint.lname, tempPoint.latitude, tempPoint.longitude);
        // Trouve la station la plus proche
        StopEntry nearestStop = tempPoint.resolve();
        return nearestStop;
    }

}
