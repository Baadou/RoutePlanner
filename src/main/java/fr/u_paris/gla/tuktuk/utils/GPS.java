package fr.u_paris.gla.tuktuk.utils;

/**
 * Classe utilitaire pour les calculs géographiques liés au GPS.
 * Ne peut être instanciée.
 * 
 */
public final class GPS {

    /** Angle plat exprimé en degrés. */
    private static final int FLAT_ANGLE_DEGREE = 180;
    /** Rayon moyen de la Terre en kilomètres. */
    private static final double EARTH_RADIUS = 6_371.0;

    /**
     * Constructeur privé pour classe utilitaire.
     */
    private GPS() {
        // Classe utilitaire
    }

    /**
     * Convertit un angle exprimé en degrés en radians.
     * 
     * @param degree l'angle en degrés
     * @return l'angle équivalent en radians
     */
    private static double degreeToRadian(double degree) {
        return degree / FLAT_ANGLE_DEGREE * Math.PI;
    }

    /**
     * Calcule la distance à vol d'oiseau entre deux points GPS en utilisant la
     * formule de Haversine.
     * 
     * @param latitude1  latitude du premier point en degrés
     * @param longitude1 longitude du premier point en degrés
     * @param latitude2  latitude du second point en degrés
     * @param longitude2 longitude du second point en degrés
     * @return distance entre les deux points en kilomètres
     */
    public static double distance(double latitude1, double longitude1, double latitude2,
            double longitude2) {

        latitude1 = degreeToRadian(latitude1);
        latitude2 = degreeToRadian(latitude2);
        longitude1 = degreeToRadian(longitude1);
        longitude2 = degreeToRadian(longitude2);

        double deltaLatitude = latitude2 - latitude1;
        double deltaLongitude = longitude2 - longitude1;
        double a = Math.pow(Math.sin(deltaLatitude / 2), 2)
                + Math.pow(Math.sin(deltaLongitude / 2), 2)
                        * Math.cos(latitude1)
                        * Math.cos(latitude2);

        return EARTH_RADIUS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
