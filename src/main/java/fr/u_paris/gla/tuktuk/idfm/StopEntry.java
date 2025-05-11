package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;

/**
 * Représente une station de transport.
 * 
 * Contient le nom de la station, ses coordonnées géographiques et
 * les bifurcations vers les arrêts suivants pour chaque trace.
 * 
 */
public class StopEntry implements Comparable<StopEntry> {
    /**
     * Nom de la station.
     */
    public final String lname;
    /**
     * Longitude de la station.
     */
    public final double longitude;
    /**
     * Latitude de la station.
     */
    public final double latitude;
    /**
     * Map reliant chaque trace à la liste des paires (arrêt suivant, chemin).
     */
    private Map<TraceEntry, List<Entry<StopEntry, Path>>> nextstops = new HashMap<>();

    /**
     * Crée une nouvelle instance de StopEntry.
     * 
     * @param lname     nom de la station
     * @param latitude  latitude de la station
     * @param longitude longitude de la station
     */
    public StopEntry(String lname, double latitude, double longitude) {
        super();
        this.lname = lname;
        this.longitude = longitude;
        this.latitude = latitude;
    }

    /**
     * Copie une instance de StopEntry.
     * 
     * @param stop instance à copier
     */
    public StopEntry(StopEntry stop) {
        super();
        this.lname = stop.lname;
        this.latitude = stop.latitude;
        this.longitude = stop.longitude;
    }

    /**
     * Retourne une représentation textuelle de la station sous la forme :
     * "nom [latitude, longitude]".
     * 
     * @return chaîne représentant la station
     */
    @Override
    public String toString() {
        return MessageFormat.format("{0} [{1}, {2}]", this.lname, this.latitude, //$NON-NLS-1$
                this.longitude);
    }

    /**
     * Compare cette station à une autre selon latitude, longitude puis nom.
     * 
     * @param o autre {@link StopEntry} à comparer
     * @return un entier négatif, zéro ou positif si cette instance est
     *         respectivement avant, égale ou après l'autre instance
     */
    @Override
    public int compareTo(StopEntry o) {
        if (latitude < o.latitude) {
            return -1;
        }
        if (latitude > o.latitude) {
            return 1;
        }
        if (longitude < o.longitude) {
            return -1;
        }
        if (longitude > o.longitude) {
            return 1;
        }
        return lname.compareTo(o.lname);
    }

    /**
     * Calcule le code de hachage de la station.
     * 
     * @return code de hachage basé sur le nom et les coordonnées
     */
    @Override
    public int hashCode() {
        return Objects.hash(latitude, lname, longitude);
    }

    /**
     * Vérifie l'égalité entre cette station et un autre objet.
     * 
     * @param obj objet à comparer
     * @return true si l'objet est une station équivalente, false sinon
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        StopEntry other = (StopEntry) obj;
        return Double.doubleToLongBits(latitude) == Double
                .doubleToLongBits(other.latitude) && Objects.equals(lname, other.lname)
                && Double.doubleToLongBits(longitude) == Double
                        .doubleToLongBits(other.longitude);
    }

    /**
     * Ajoute un arrêt suivant pour une trace donnée.
     * 
     * @param s arrêt suivant
     * @param p chemin menant à cet arrêt
     * @param t trace associée à la bifurcation
     */
    public void setNextStop(StopEntry s, Path p, TraceEntry t) {
        this.nextstops.computeIfAbsent(t, key -> new ArrayList<>()).add(new AbstractMap.SimpleEntry<>(s, p));
    }

    /**
     * Récupère la paire (arrêt suivant, chemin) correspondant à une bifurcation
     * donnée pour une trace.
     * 
     * Si l'indice fourni est supérieur au nombre d'entrées :
     * - s'il n'y a qu'une entrée, on effectue une recherche récursive sur cette
     * entrée ;
     * - sinon, renvoie null.
     * 
     * @param indiceBuffurcation numéro de la bifurcation (1-based)
     * @param t                  trace pour laquelle on recherche la bifurcation
     * @return paire (arrêt suivant, chemin) ou null si introuvable
     */
    public Entry<StopEntry, Path> getPathEntry(int indiceBuffurcation, TraceEntry t) {
        List<Entry<StopEntry, Path>> entries = nextstops.get(t);
        if (entries == null)
            return null;

        int index = indiceBuffurcation - 1; // ajustement en base 0
        System.out.println("taille entry " + entries.size());
        System.out.println("indicebuff " + indiceBuffurcation);
        if (indiceBuffurcation > entries.size()) {
            if (entries.size() == 1) {
                StopEntry nextStop = entries.get(0).getKey();
                System.out.println("dans nextstop " + nextStop);
                return nextStop.getPathEntry(indiceBuffurcation, t);
            } else {
                return null;
            }
        }
        return entries.get(index);
    }
}
