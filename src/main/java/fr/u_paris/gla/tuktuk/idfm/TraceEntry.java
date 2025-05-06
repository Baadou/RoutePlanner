/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.logging.Logger;

/**
 * Representation of a transport line
 * 
 * @author Emmanuel Bigeon
 */
public final class TraceEntry {

    public final String lname;
    private List<Path> paths = new ArrayList<>();
    public final TraceType type;
    public final String color;
    private LocalTime lastAssignedTime;

    /**
     * Create a transport line.
     * 
     * @param lname the name of the line
     */
    public TraceEntry(String lname, String type, String color) {
        super();
        this.lname = lname;
        this.type = convertoTraceType(type, lname);
        this.color = color;
        this.lastAssignedTime = this.type.firstpassing;

    }

    public TraceType getType() {
        return this.type;
    }

    /**
     * Enum représentant les différents types de trajets disponibles.
     * <p>
     * Chaque type de trajet a des propriétés associées :
     * <ul>
     * <li>fréquence des passages (en minutes)</li>
     * <li>heure de premier passage</li>
     * <li>heure de dernier passage</li>
     * <li>vitesse maximale (en km/h)</li>
     * <li>accélération moyenne (en m/s²)</li>
     * </ul>
     * </p>
     */
    public enum TraceType {

        BUS(10, LocalTime.of(5, 45), LocalTime.of(00, 45), 13, 0.8),
        METRO(5, LocalTime.of(5, 30), LocalTime.of(1, 15), 35, 1.0),
        TRAM(10, LocalTime.of(5, 00), LocalTime.of(1, 0), 25, 1.2),
        RAIL(15, LocalTime.of(4, 30), LocalTime.of(1, 15), 40, 1.0),
        FUNICULAR(20, LocalTime.of(8, 00), LocalTime.of(22, 00), 10, 0.5),
        NOCTILIEN(15, LocalTime.of(00, 30), LocalTime.of(05, 30), 13, 1.2);

        public final int frequence;
        public final LocalTime firstpassing;
        public final LocalTime lastPassing;
        public final int max_speed; /* speed in km/h */
        public final double acceleration;

        private TraceType(int frequence, LocalTime d, LocalTime e, int speed, double acc) {
            this.frequence = frequence;
            this.firstpassing = d;
            this.lastPassing = e;
            max_speed = speed;
            acceleration = acc;

        }

        public String toString() {
            switch (this) {
                case BUS:
                    return "BUS";
                case TRAM:
                    return "tram";
                case RAIL:
                    return "RER";
                case FUNICULAR:
                    return "Funicular";
                case NOCTILIEN:
                    return "Noctilien";
                default:
                    return "Metro";

            }

        }

    }

    /**
     * * Convertit une chaîne représentant un type de transport en un type de trajet
     * {@link TraceType}.
     * 
     * @param type
     * @param lname
     * @return TraceType
     */
    private TraceType convertoTraceType(String type, String lname) {
        switch (type) {
            case "Bus":
                if (lname.length() >= 2 &&
                        lname.toUpperCase().charAt(0) == 'N' &&
                        Character.isDigit(lname.toUpperCase().charAt(1))) {
                    return TraceType.NOCTILIEN;
                }
                return TraceType.BUS;

            case "Tram":
                return TraceType.TRAM;
            case "Rail":
                return TraceType.RAIL;
            case "Funicular":
                return TraceType.FUNICULAR;
            default:
                return TraceType.METRO;
        }

    }

    public void cleanPaths() {
        for (Path p : paths) {
            p.clean();
        }
    }

    public List<Path> getPaths() {
        return new ArrayList<>(paths);

    }

    public void addPath(List<StopEntry> path) {
        paths.add(new Path(path));
    }

    public void fillHoraire() {

        for (Path path : paths) {
            if (isNotValidTimeRange(lastAssignedTime, type.firstpassing, type.lastPassing)) {
                this.lastAssignedTime = type.firstpassing;
            }
            path.setTime(lastAssignedTime, this.type);
            this.lastAssignedTime = this.lastAssignedTime.plusMinutes(this.type.frequence);

        }
    }

    private boolean isNotValidTimeRange(LocalTime current, LocalTime firstPassing, LocalTime lastPassing) {
        if (firstPassing.isBefore(lastPassing)) {
            return current.isBefore(firstPassing) || current.isAfter(lastPassing);
        } else {
            return current.isAfter(lastPassing) && current.isBefore(firstPassing);
        }
    }

    public String getTypeTrace() {
        return this.type.toString();
    }

}
