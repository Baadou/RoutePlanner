package fr.u_paris.gla.tuktuk.io;

import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Locale;

/**
 * Définitions des formats et conventions pour les fichiers de ce projet.
 * 
 * Cette classe fournit les index, les formateurs et les utilitaires
 * pour l’analyse et la génération des données de réseau.
 * 
 */
public final class NetworkFormat {

    public static final int NUMBER_COLUMNS = 11;
    public static final int GPS_PRECISION = 18;

    // format du fichier réseau
    public static final int LINE_INDEX = 0;
    public static final int VARIANT_INDEX = 1;
    public static final int START_INDEX = 2;
    public static final int STOP_INDEX = 4;
    public static final int DURATION_INDEX = 6;
    public static final int TRACE_TYPE_INDEX = 7;
    public static final int DISTANCE_INDEX = 8;
    public static final int DEPARTTIME_INDEX = 9;
    public static final int LINE_COLOR_INDEX = 10;

    private static final DateTimeFormatter DURATION_FORMATTER = DateTimeFormatter
            .ofPattern("HH:mm:ss");
    private static final NumberFormat DURATION_SECONDS_FORMATTER = NumberFormat
            .getIntegerInstance(Locale.ENGLISH);
    static {
        // impose au moins deux chiffres pour la partie entière des secondes
        DURATION_SECONDS_FORMATTER.setMinimumIntegerDigits(2);
    }
    private static final Temporal ZERO = LocalTime.parse("00:00:00");

    /** Constructeur privé pour classe utilitaire */
    private NetworkFormat() {
        // classe à méthodes statiques
    }

    /**
     * Analyse une chaîne de la forme MM:SS pour en obtenir une Duration négative.
     *
     * @param duration chaîne au format minutes:secondes (MM:SS)
     * @return la durée entre la valeur fournie et zéro
     */
    public static Duration parseDuration(String duration) {
        LocalTime time = LocalTime.parse("00:" + duration, DURATION_FORMATTER);
        return Duration.between(time, ZERO);
    }

    /**
     * Formate une Duration en une chaîne minutes:secondes (MM:SS).
     *
     * @param duration la durée à formater
     * @return chaîne au format minutes:secondes
     */
    public static String formatDuration(Duration duration) {
        return Long.toString(duration.toMinutes()) + ":"
                + DURATION_SECONDS_FORMATTER.format(duration.toSecondsPart());
    }

    /**
     * Fournit un formateur de nombres pour afficher des coordonnées GPS
     * avec la précision définie.
     *
     * @return un NumberFormat configuré pour les coordonnées GPS
     */
    public static NumberFormat getGPSFormatter() {
        NumberFormat instance = NumberFormat.getNumberInstance(Locale.ENGLISH);
        instance.setMaximumFractionDigits(GPS_PRECISION);
        return instance;
    }

    /**
     * Estime le temps de trajet en secondes selon la distance et le type de
     * transport.
     *
     * @param distance      distance à parcourir en kilomètres
     * @param transportType type de transport (metro, rer, tram, marche, bus, ...)
     * @return temps estimé du trajet en secondes
     */
    public static long estimateTravelSeconds(double distance, String transportType) {
        double speed, stopTime; // km/h et durée d'arrêt en minutes

        switch (transportType.toLowerCase()) {
            case "metro":
                speed = 35.0;
                stopTime = 0.2;
                break;
            case "rer":
                speed = 40.0;
                stopTime = 0.6;
                break;
            case "tram":
                speed = 25.0;
                stopTime = 0.5;
                break;
            case "marche":
            case "walk":
                speed = 5.5;
                stopTime = 0.0;
                break;
            default: // bus ou inconnu
                speed = 15.0;
                stopTime = 0.5;
                break;
        }

        double totalMinutes = (distance / speed * 60) + stopTime;
        return (long) (totalMinutes * 60); // conversion en secondes
    }

    /**
     * Retourne la pénalité en secondes appliquée lors d’un transfert
     * entre deux lignes, selon le type de transport.
     *
     * @param transportType type de transport concerné
     * @return durée de pénalité en secondes
     */
    public static int getTransferPenaltySeconds(String transportType) {
        if (transportType == null) {
            System.out.println("transportType est null");
            return 240; // 4 minutes par défaut
        }

        switch (transportType.toLowerCase()) {
            case "metro":
                return 180; // 2 min 30 s
            case "rer":
                return 360; // 6 min
            case "bus":
            case "noctilien":
                return 480; // 8 min
            case "tram":
                return 300; // 5 min
            case "marche":
            case "walk":
                return 0; // pas de pénalité à pied
            default:
                return 240; // 4 min par défaut
        }
    }
}
