package fr.u_paris.gla.tuktuk.idfm;

import java.util.ArrayList;
import java.util.List;

import fr.u_paris.gla.tuktuk.utils.GPS;

public class WalkingPathEntry {
    // La classe n'a pas lieu d'être, elle est présente uniquement pour contenir les
    // fonctions en attendant que la classe pour calculer le trajet ne soit
    // implémenté

    /**
     * Trouve la station la plus proche d'un point donné
     * 
     * @param stops     Liste des arrêts connus
     * @param latitude
     * @param longitude
     * @return La station la plus proche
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
     * Trouve les stations proches et les retourne en tant que
     * connexions potentielles.
     * 
     * @param stops       Liste des arrêts connus
     * @param maxDistance Distance max en mètres pour considérer la marche
     * @return Liste des connexions piétonnes possibles
     */
    public static List<String[]> findNearbyStations(List<StopEntry> stops, double maxDistance) {

        List<String[]> nearbyStations = new ArrayList<>();

        for (int i = 0; i < stops.size(); i++) {
            StopEntry s1 = stops.get(i);
            for (int j = i + 1; j < stops.size(); j++) {

                StopEntry s2 = stops.get(j);

                // Convertir en mètres
                double distance = GPS.distance(s1.latitude, s1.longitude, s2.latitude, s2.longitude) * 1000;

                if (distance <= maxDistance) {
                    nearbyStations.add(new String[] { s1.lname, s2.lname, String.format("%.2f", distance) });
                }
            }
        }
        return nearbyStations;
    }

}
