package fr.u_paris.gla.tuktuk.utils;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public class StopTools {

    /**
     * Génère une clé unique pour une station à partir de son nom et coordonnées
     */
    public static String generateKey(String lname, double lat, double lon) {
        return String.format("%s@%.5f,%.5f", lname.trim(), lat, lon);
    }

    /**
     * Vérifie si deux stations sont suffisamment proches pour être fusionnées
     */
    public static boolean isCloseEnough(StopEntry a, StopEntry b, double thresholdKm) {
        return GPS.distance(a.latitude, a.longitude, b.latitude, b.longitude) <= thresholdKm;
    }

    /**
     * Calcule la distance (en km) entre deux stations
     */
    public static double computeDistance(StopEntry a, StopEntry b) {
        return GPS.distance(a.latitude, a.longitude, b.latitude, b.longitude);
    }
    
    
}