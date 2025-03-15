package fr.u_paris.gla.tuktuk.idfm;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.Response;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.ws.rs.core.MediaType;

public class OpenRouteService {

    static String apiKey = "5b3ce3597851110001cf624838efe7e707644f92b370438b6d4bc2e0"; //la clé de MASSET Mael -> https://api.openrouteservice.org/
    static String apiURL = "https://api.openrouteservice.org/v2/directions/";
    static String profile = "foot-walking"; //driving-car driving-hgv cycling-regular cycling-mountain cycling-road foot-walking foot-hiking wheelchair
    static String startLon = "2.3791547";
    static String startLat = "48.8292637";
    static String endLon = "2.3787655";
    static String endLat = "48.827071";
    static String completeURL = apiURL + profile + "?api_key=" + apiKey + "&start=" + startLon + "," + startLat + "&end=" + endLon + "," + endLat;
    public static void main(String[] args) throws Exception {

        Client client = ClientBuilder.newClient();
        Response response = client.target(completeURL)
        .request(MediaType.TEXT_PLAIN_TYPE)
        .header("Accept", "application/json, application/geo+json, application/gpx+xml, img/png; charset=utf-8")
        .get();

        System.out.println("status: " + response.getStatus());
        System.out.println("headers: " + response.getHeaders());
        System.out.println("");
        String responseString = response.readEntity(String.class);
        System.out.println("body:" + responseString);
        JsonObject json = JsonParser.parseString(responseString).getAsJsonObject();
        JsonObject features = json.get("features").getAsJsonArray().get(0).getAsJsonObject();
        JsonObject properties = features.get("properties").getAsJsonObject();
        JsonObject summary = properties.get("summary").getAsJsonObject();
        String distance = summary.get("distance").getAsString();
        System.out.println(distance);
    }
}
