package fr.u_paris.gla.tuktuk.idfm;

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
        String responseString = getWalkingPathFromCoordinates("2.3791547","48.8292637","2.3787655","48.827071");
        System.out.println("body:" + responseString);
        JsonObject json = JsonParser.parseString(responseString).getAsJsonObject();
        JsonObject features = json.get("features").getAsJsonArray().get(0).getAsJsonObject();
        JsonObject properties = features.get("properties").getAsJsonObject();
        JsonObject summary = properties.get("summary").getAsJsonObject();
        String distance = summary.get("distance").getAsString();
        System.out.println(distance);
    }
}
