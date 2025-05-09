/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;

/**
 * Representation of a transport line
 * 
 * @author Emmanuel Bigeon
 */
public final class TraceEntry {

    public final String lname;
    private List<Path> paths = new ArrayList<>();
    private HashSet<StopEntry> terminus = new HashSet<>();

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

        BUS(10, LocalTime.of(5, 45), LocalTime.of(00, 45), 10),
        METRO(5, LocalTime.of(5, 30), LocalTime.of(1, 15), 30),
        TRAM(10, LocalTime.of(5, 00), LocalTime.of(1, 0), 25),
        RAIL(15, LocalTime.of(4, 30), LocalTime.of(1, 15), 60),
        FUNICULAR(20, LocalTime.of(8, 00), LocalTime.of(22, 00), 8),
        NOCTILIEN(15, LocalTime.of(00, 30), LocalTime.of(05, 30), 10);

        public final int frequence;
        public final LocalTime firstpassing;
        public final LocalTime lastPassing;
        public final int max_speed; /* speed in km/h */

        private TraceType(int frequence, LocalTime d, LocalTime e, int speed) {
            this.frequence = frequence;
            this.firstpassing = d;
            this.lastPassing = e;
            max_speed = speed;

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
        switch (type.toLowerCase()) {
            case "bus":
                if (lname.length() >= 2 &&
                        lname.toUpperCase().charAt(0) == 'N' &&
                        Character.isDigit(lname.charAt(1))) {
                    return TraceType.NOCTILIEN;
                }
                return TraceType.BUS;

            case "tram":
                return TraceType.TRAM;
            case "rail":
                return TraceType.RAIL;
            case "funicular":
                return TraceType.FUNICULAR;
            default:
                return TraceType.METRO;
        }

    }

    /**
     * fonction qui permet de supprimer sur tous les chemin les doublons consecutif
     * 
     * @param void
     * @return void
     */
    public void cleanPaths() {
        for (Path p : paths) {
            p.clean();
        }
    }

    /**
     * getter tous les chemin
     * 
     * @return
     */

    public List<Path> getPaths() {
        return new ArrayList<>(paths);

    }

    /**
     * ajouter un chemin
     * 
     * @param path
     *             void
     */

    public void addPath(List<StopEntry> path) {
        Path path_=new Path(new ArrayList<>(path));
        paths.add(path_);
        ajouteTerminus(path.get(0));
    }

    /**
     * aouter le path dans le hashMap qui identifie les ligne par leur terminus
     * @param terminus
     * @param path
     */
    public void ajouteTerminus(StopEntry terminus) {
        this.terminus.add(terminus);
    }

    public void addPath(Path path) {
        paths.add(path);
        ajouteTerminus(path.getStop(0));
    }


    public void setAllBifucation(){
        for(Path p : paths){
            p.setBiffucation(this);
        }
    }

    /**
     * attribuer une heure de depart à chaque station
     * void
     * void
     */

    public void fillHoraire() {

        for (Path path : paths) {
            if (isNotValidTimeRange(lastAssignedTime.plusSeconds(path.getTotalTraveledTime(type).getSeconds()),
                    type.firstpassing, type.lastPassing)) {
                this.lastAssignedTime = type.firstpassing;
            }
            path.setTime(lastAssignedTime);
            this.lastAssignedTime = this.lastAssignedTime.plusMinutes(this.type.frequence);

        }
    }

    /**
     * Vérifie si une heure donnée {@code current} se trouve en dehors de
     * l'intervalle horaire défini par {@code firstPassing} et {@code lastPassing}.
     * <p>
     * Cette méthode gère deux cas :
     * <ul>
     * <li>Si {@code firstPassing} est avant {@code lastPassing} : l'intervalle est
     * considéré comme dans la même journée (ex: 06:00 - 22:00).</li>
     * <li>Si {@code firstPassing} est après {@code lastPassing} : l'intervalle
     * traverse minuit (ex: 22:00 - 05:00).</li>
     * </ul>
     *
     * @param current      L'heure actuelle à tester.
     * @param firstPassing L'heure de début de l'intervalle.
     * @param lastPassing  L'heure de fin de l'intervalle.
     * @return {@code true} si {@code current} est en dehors de l'intervalle,
     *         {@code false} sinon.
     */

    public static  boolean isNotValidTimeRange(LocalTime current, LocalTime firstPassing, LocalTime lastPassing) {
        if (firstPassing.isBefore(lastPassing)) {
            return current.isBefore(firstPassing) || current.isAfter(lastPassing);
        } else {
            return current.isAfter(lastPassing) && current.isBefore(firstPassing);
        }
    }

    /**
     * get le type de la ligne
     * 
     * @return
     */

    public TraceType getType() {
        return this.type;
    }


    public Path getPathWithBifurcationIndices(List<Integer>l,StopEntry terminus){
        Entry <StopEntry,Path> resul=null;
        for(Integer indice :l){
            if(resul==null){
                resul=terminus.getPathEntry(indice, this);
                System.out.println(resul.getKey());
                
            }else{
                resul=resul.getKey().getPathEntry(indice, this);
                System.out.println(resul.getKey());
            }
            if(resul==null){
                return null;
            }
        }
        
        return resul.getValue();
        

    }
    
    




    public static void main(String[] arg) {
        Duration d = Duration.ofMinutes(5); // Durée de 5 minutes
        long seconds = d.getSeconds(); // Retourne 300
        System.out.println("Durée en secondes : " + seconds);

    }

}
