/**
 * 
 */
package fr.u_paris.gla.tuktuk.io;

import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Locale;

/**
 * Definition of the formats of files for this project.
 * 
 * @author Emmanuel Bigeon
 */
public final class NetworkFormat {

    public static final int NUMBER_COLUMNS = 11;
    public static final int GPS_PRECISION = 18;

    // format of the network file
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
        // permet de preciser le nombre chiffre minimale dans la prtie entiere à
        // afficher.
        DURATION_SECONDS_FORMATTER.setMinimumIntegerDigits(2);
    }
    private static final Temporal ZERO = LocalTime.parse("00:00:00");

    /** Hidden constructor for utility class */
    private NetworkFormat() {
        // Tool class
    }

    // Cela retourne une valeur negative
    public static Duration parseDuration(String duration) {
        LocalTime time = LocalTime.parse("00:" + duration, DURATION_FORMATTER);
        return Duration.between(time, ZERO);
    }

    // format MM:SS

    public static String formatDuration(Duration duration) {
        return Long.toString(duration.toMinutes()) + ":"
                + DURATION_SECONDS_FORMATTER.format(duration.toSecondsPart());
    }

    /**
     * Get a formatter for the numbers in a GPS coordinate pair
     * 
     * @return the formatter for numbers in a GPS coordinate pair
     */
    public static NumberFormat getGPSFormatter() {
        NumberFormat instance = NumberFormat.getNumberInstance(Locale.ENGLISH);
        instance.setMaximumFractionDigits(GPS_PRECISION);
        return instance;
    }

    public static long estimateTravelSeconds(double distance, String transportType) {
        double speed, stopTime; // en km/h et minutes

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
                speed = 28.0;
                stopTime = 0.5;
                break;
            case "marche":
            case "walk":
                speed = 5.0;
                stopTime = 0.0;
                break;
            default: // bus ou inconnu
                speed = 15.0;
                stopTime = 0.5;
                break;
        }

        double totalMinutes = (distance / speed * 60.0) + stopTime;
        return (long) (totalMinutes * 60); // convertit en secondes
    }

    public static int getTransferPenaltySeconds(String transportType) {
        if (transportType == null) {
            System.out.println("transportType est null");
            return 240; // Valeur par défaut = 4min
        }

        switch (transportType.toLowerCase()) {
            case "metro":
                return 150; // 2min30
            case "rer":
                return 360; // 6min
            case "bus":
            case "noctilien":
                return 480; // 8min

            case "tram":
                return 300; // 5min

            case "marche":
            case "walk":
                return 0;

            default:
                // System.out.println("transportType inconnu : " + transportType);
                return 240; // par défaut : 4min
        }
    }

}
