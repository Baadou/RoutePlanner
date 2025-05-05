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
    
    
    /** A tool method to give a delay to go through a certain distance.
     * <p>
     * This is a model with an linear acceleration and deceleration periods and a
     * constant speed in between.
     * 
     * The time is calculated by summing the time spent in the acceleration/deceleration phases and the time spent
     * traveling at maximum speed, with an additional fixed dwell time.
     * 
     * @param distance the distance (in km)
     * @param max_speed 
     * @param accelerationMS acceleration M/S**2
     * @return the duration of the trip (in hours) */
    public static double distanceToTime(double distance , int max_speedKMH,double accelerationMS) {
        if(distance<=0 || max_speedKMH<=0 || accelerationMS<=0) return 0;

        // conversion from km/h to m/s

        double speedMS=max_speedKMH*(1000.0/3600.0);


        // calulate acceleration distance  en M
        double distanceAcc=Math.pow(speedMS, 2)/ (2*accelerationMS);


        // calculate time en heure
            
        double timeacce_decc=Math.sqrt( (2*distanceAcc)/ accelerationMS ) /3600;

        /* convert to km */
        double TWO_ACCELERATION_DISTANCE =  2*distanceAcc / 1000;


        double time=0;

        if(distance>TWO_ACCELERATION_DISTANCE){
            time=(distance-TWO_ACCELERATION_DISTANCE)/max_speedKMH;
        }
        return time+timeacce_decc;
        

        
    }

    public static double distanceToTime(double distance , int speed){
        return distance/speed;
    } 
}