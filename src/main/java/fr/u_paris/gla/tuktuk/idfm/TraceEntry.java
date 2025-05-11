package fr.u_paris.gla.tuktuk.idfm;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;

/**
 * Représente une ligne de transport.
 * 
 * Contient le nom de la ligne, son type, sa couleur, ainsi que la liste des
 * chemins (Path) associés et leurs terminus.
 * 
 * @author Emmanuel Bigeon
 */
public final class TraceEntry {

    /**
     * Nom de la ligne (ex : "1", "A", "T2").
     */
    public final String lname;

    /**
     * Liste des chemins possibles pour cette ligne.
     */
    private List<Path> paths = new ArrayList<>();

    /**
     * Ensemble des stations de terminus pour cette ligne.
     */
    private HashSet<StopEntry> terminus = new HashSet<>();

    /**
     * Type de la ligne (BUS, METRO, etc.) avec ses propriétés associées :
     * fréquence, horaire du premier et dernier passage, vitesse maximale.
     */
    public final TraceType type;

    /**
     * Couleur associée à la ligne (code hexadécimal ou nom de couleur).
     */
    public final String color;

    /**
     * Heure du dernier passage attribué, utilisée pour générer les horaires.
     */
    private LocalTime lastAssignedTime;

    /**
     * Enumération des types de ligne disponibles.
     * 
     * Chaque type définit :
     * - la fréquence de passage en minutes,
     * - l'heure du premier passage,
     * - l'heure du dernier passage,
     * - la vitesse maximale en km/h.
     */
    public enum TraceType {

        BUS(10, LocalTime.of(5, 45), LocalTime.of(0, 45), 10),
        METRO(5, LocalTime.of(5, 30), LocalTime.of(1, 15), 30),
        TRAM(10, LocalTime.of(5, 0), LocalTime.of(1, 0), 25),
        RAIL(15, LocalTime.of(4, 30), LocalTime.of(1, 15), 60),
        FUNICULAR(20, LocalTime.of(8, 0), LocalTime.of(22, 0), 8),
        NOCTILIEN(15, LocalTime.of(0, 30), LocalTime.of(5, 30), 10);

        /**
         * Fréquence de passage en minutes.
         */
        public final int frequence;

        /**
         * Horaire du premier passage.
         */
        public final LocalTime firstpassing;

        /**
         * Horaire du dernier passage.
         */
        public final LocalTime lastPassing;

        /**
         * Vitesse maximale en km/h.
         */
        public final int max_speed;

        /**
         * Constructeur interne de l'énumération TraceType.
         * 
         * @param frequence    fréquence de passage en minutes
         * @param firstpassing heure du premier passage
         * @param lastPassing  heure du dernier passage
         * @param speed        vitesse maximale en km/h
         */
        private TraceType(int frequence, LocalTime firstpassing, LocalTime lastPassing, int speed) {
            this.frequence = frequence;
            this.firstpassing = firstpassing;
            this.lastPassing = lastPassing;
            this.max_speed = speed;
        }

        /**
         * Retourne le nom du type de ligne tel que reconnu dans le réseau.
         * 
         * @return chaîne descriptive du type
         */
        @Override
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
     * Construit une nouvelle TraceEntry.
     * 
     * @param lname nom de la ligne
     * @param type  chaîne indiquant le type de transport ("bus", "tram", etc.)
     * @param color couleur de la ligne
     */
    public TraceEntry(String lname, String type, String color) {
        super();
        this.lname = lname;
        this.type = convertoTraceType(type, lname);
        this.color = color;
        this.lastAssignedTime = this.type.firstpassing;
    }

    /**
     * Convertit une chaîne de type en TraceType.
     * 
     * Gère également les noctiliens (lignes commençant par 'N' suivi d'un chiffre).
     * 
     * @param type  chaîne de type (par exemple "bus", "tram", "rail", "funicular")
     * @param lname nom de la ligne pour détecter les "Noctilien"
     * @return TraceType correspondant
     */
    private TraceType convertoTraceType(String type, String lname) {
        switch (type.toLowerCase()) {
            case "bus":
                if (lname.length() >= 2 &&
                        Character.toUpperCase(lname.charAt(0)) == 'N' &&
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
     * Supprime les doublons consécutifs dans chacun des chemins de la ligne.
     */
    public void cleanPaths() {
        for (Path p : paths) {
            p.clean();
        }
    }

    /**
     * Retourne la liste des chemins configurés pour cette ligne.
     * 
     * @return nouvelle liste de Path
     */
    public List<Path> getPaths() {
        return new ArrayList<>(paths);
    }

    /**
     * Ajoute un chemin défini par une liste de StopEntry.
     * 
     * @param path liste de StopEntry formant le chemin
     */
    public void addPath(List<StopEntry> path) {
        Path p = new Path(new ArrayList<>(path));
        paths.add(p);
        ajouteTerminus(path.get(0));
    }

    /**
     * Ajoute un chemin déjà instancié.
     * 
     * @param path instance de Path à ajouter
     */
    public void addPath(Path path) {
        paths.add(path);
        ajouteTerminus(path.getStop(0));
    }

    /**
     * Enregistre un terminus (arrêt de départ) de la ligne.
     * 
     * @param terminus arrêt de départ d'un chemin
     */
    public void ajouteTerminus(StopEntry terminus) {
        this.terminus.add(terminus);
    }

    /**
     * Détermine toutes les bifurcations pour chaque chemin de la ligne.
     */
    public void setAllBifucation() {
        for (Path p : paths) {
            p.setBiffucation(this);
        }
    }

    /**
     * Génère les horaires de passage pour chaque chemin de la ligne.
     * 
     * Réinitialise lastAssignedTime si on dépasse le créneau valide.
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
     * Vérifie si un horaire est hors de l'intervalle [firstPassing, lastPassing].
     * 
     * Gère les intervalles traversant minuit.
     * 
     * @param current      heure à tester
     * @param firstPassing heure de début de service
     * @param lastPassing  heure de fin de service
     * @return true si hors service, false sinon
     */
    public static boolean isNotValidTimeRange(LocalTime current, LocalTime firstPassing, LocalTime lastPassing) {
        if (firstPassing.isBefore(lastPassing)) {
            return current.isBefore(firstPassing) || current.isAfter(lastPassing);
        } else {
            return current.isAfter(lastPassing) && current.isBefore(firstPassing);
        }
    }

    /**
     * Retourne le type de la ligne.
     * 
     * @return TraceType de cette ligne
     */
    public TraceType getType() {
        return this.type;
    }

    /**
     * Récupère le chemin associé aux indices de bifurcation fournis, à partir
     * d'un terminus donné.
     * 
     * Parcourt récursivement les bifurcations selon la liste d'indices.
     * 
     * @param l        liste d'indices de bifurcation (1-based)
     * @param terminus arrêt de départ pour la recherche
     * @return Path correspondant ou null si introuvable
     */
    public Path getPathWithBifurcationIndices(List<Integer> l, StopEntry terminus) {
        Entry<StopEntry, Path> resul = null;
        for (Integer indice : l) {
            if (resul == null) {
                resul = terminus.getPathEntry(indice, this);
            } else {
                resul = resul.getKey().getPathEntry(indice, this);
            }
        }
        return resul.getValue();
    }
}
