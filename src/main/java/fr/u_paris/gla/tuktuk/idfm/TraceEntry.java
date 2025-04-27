/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a transport line
 * 
 * @author Emmanuel Bigeon
 */
public final class TraceEntry {
    public final String lname;
    private List<List<StopEntry>> paths = new ArrayList<>();
    public final TraceType type;
    public final String color;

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
    }

    public enum TraceType {

        BUS(10, LocalDateTime.of(LocalDate.now(), LocalTime.of(5, 45)),
                LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(00, 45)), 40, 0.8),
        METRO(5, LocalDateTime.of(LocalDate.now(), LocalTime.of(5, 30)),
                LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(1, 15)), 70, 1.0),
        TRAM(10, LocalDateTime.of(LocalDate.now(), LocalTime.of(5, 00)),
                LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(1, 0)), 50, 1.2),
        RAIL(15, LocalDateTime.of(LocalDate.now(), LocalTime.of(4, 30)),
                LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(1, 15)), 120, 1.0),
        FUNICULAR(20, LocalDateTime.of(LocalDate.now(), LocalTime.of(8, 00)),
                LocalDateTime.of(LocalDate.now(), LocalTime.of(22, 00)), 30, 0.5),
        NOCTILIEN(15, LocalDateTime.of(LocalDate.now(), LocalTime.of(00, 30)),
                LocalDateTime.of(LocalDate.now(), LocalTime.of(05, 30)), 80, 1.2);
        ;

        public final int frequence;
        public final LocalDateTime firstpassing;
        public final LocalDateTime lastPassing;
        /* speed in km/h */
        public final int max_speed;
        public final double acceleration;

        private TraceType(int frequence, LocalDateTime d, LocalDateTime e, int speed, double acc) {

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
        for (int i = 0; i < paths.size(); i++) {
            List<StopEntry> originalPath = paths.get(i);
            List<StopEntry> cleanedPath = new ArrayList<>();

            StopEntry last = null;
            for (StopEntry s : originalPath) {
                if (s != last) {
                    cleanedPath.add(s);
                } else {
                    System.out.println("[CLEAN] doublon consécutif supprimé dans path " + i + " : " + s.lname);
                }
                last = s;
            }

            paths.set(i, cleanedPath);
        }
    }

    // FIXME list of lists are bad practice in direct access...
    /** @return the list of paths */

    /*
     * public StopEntry[][] getPaths() {
     * return paths.stream()
     * .map(path->path.toArray(new StopEntry[path.size()]))
     * .collect(Collectors.toList());
     * 
     * 
     * }
     */

    public List<List<StopEntry>> getPaths() {
        return new ArrayList<>(paths);

    }

    public void addPath(List<StopEntry> path) {
        paths.add(new ArrayList<>(path));
    }

    /**
     * @param void
     *             All terminus stop will fill with first passing time
     *             need to be called before use traceEntry
     */

    public void fillHoraire() {
        for (int i = 0; i < paths.size(); i++) {
            List<StopEntry> l = paths.get(i);
            l.get(0).setTime(type.firstpassing.plusMinutes(i * 60), type.lastPassing, type.frequence);
            l.get(0).setTrace(this);
            for (int j = 1; j < l.size(); j++) {
                StopEntry current = l.get(j);
                StopEntry previous = l.get(j - 1);
                if (current != previous) {
                    current.setPrec(previous);
                } else {
                    System.out.println("[DEBUG] Boucle directe dans path " + i + " : " + current.lname);
                }
                current.setTrace(this);

            }

        }
    }

    public LocalDateTime lastPassing() {
        return this.type.lastPassing;
    }

    public String getTypeTrace() {
        return this.type.toString();
    }

}
