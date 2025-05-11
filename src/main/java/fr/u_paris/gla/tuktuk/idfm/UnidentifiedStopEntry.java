package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.u_paris.gla.tuktuk.utils.GPS;
import fr.u_paris.gla.tuktuk.utils.SpatialCoordinateFinder;

/**
 * Représente un arrêt de transport non identifié,
 * associé à une liste de candidats possibles pour sa résolution.
 * 
 * Cet objet permet d’accumuler des arrêts existants géographiquement proches
 * puis de choisir le plus pertinent.
 * 
 */
public final class UnidentifiedStopEntry extends StopEntry {
    /**
     * Liste des arrêts candidats pour ce point non identifié.
     */
    private List<StopEntry> candidates = new ArrayList<>();

    /**
     * Moteur de recherche spatiale partagé,
     * utilisé pour réutiliser ou enregistrer les entrées existantes.
     */
    private static SpatialCoordinateFinder finder = new SpatialCoordinateFinder();

    /**
     * Constructeur privé.
     * Ne pas instancier directement : utiliser createuidentified pour gérer le
     * cache.
     * 
     * @param latitude  latitude de l’arrêt
     * @param longitude longitude de l’arrêt
     */
    private UnidentifiedStopEntry(double latitude, double longitude) {
        super("Unidentified", latitude, longitude);
    }

    /**
     * Renvoie la représentation textuelle de cet arrêt non identifié,
     * incluant la liste des candidats.
     * 
     * @return description de l’arrêt et de ses candidats
     */
    @Override
    public String toString() {
        return MessageFormat.format("UnidentifiedStop [candidates={0}]", this.candidates);
    }

    /**
     * Résout cet arrêt en choisissant le candidat le plus probable.
     * - si aucun candidat, renvoie null
     * - si un seul candidat, le renvoie
     * - sinon trie les candidats par distance croissante et renvoie le plus proche
     * 
     * @return le StopEntry retenu ou null si aucun candidat disponible
     */
    public StopEntry resolve() {
        if (candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() == 1) {
            return candidates.get(0);
        }
        Collections.sort(candidates, (s1, s2) -> Double.compare(
                GPS.distance(latitude, longitude, s1.latitude, s1.longitude),
                GPS.distance(latitude, longitude, s2.latitude, s2.longitude)));
        return candidates.get(0);
    }

    /**
     * Ajoute un arrêt candidat à cette entrée non identifiée.
     * 
     * @param entry candidat à ajouter
     */
    public void addCandidate(StopEntry entry) {
        candidates.add(entry);
    }

    /**
     * Ajoute plusieurs arrêts candidats en une seule opération.
     * 
     * @param list liste des candidats à ajouter
     */
    public void addAllCandidates(List<StopEntry> list) {
        this.candidates.addAll(list);
    }

    /**
     * Compare cet arrêt non identifié à un autre.
     * Deux UnidentifiedStopEntry sont égaux si leurs coordonnées et leurs listes
     * de candidats sont identiques.
     * 
     * @param obj l’objet à comparer
     * @return vrai si identiques, faux sinon
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!super.equals(obj))
            return false;
        if (getClass() != obj.getClass())
            return false;
        UnidentifiedStopEntry other = (UnidentifiedStopEntry) obj;
        if (other.latitude != this.latitude || other.longitude != this.longitude) {
            return false;
        }
        return Objects.equals(candidates, other.candidates);
    }

    /**
     * Crée ou récupère une entrée non identifiée pour ces coordonnées.
     * Si une instance existe déjà dans le finder, elle est renvoyée ;
     * sinon une nouvelle est créée et ajoutée.
     * 
     * @param latitude  latitude de l’arrêt
     * @param longitude longitude de l’arrêt
     * @return instance existante ou nouvelle d’UnidentifiedStopEntry
     */
    public static UnidentifiedStopEntry createuidentified(double latitude, double longitude) {
        UnidentifiedStopEntry unidentified = new UnidentifiedStopEntry(latitude, longitude);
        Optional<StopEntry> res = finder.getStopEntryAndAdd(unidentified);
        if (res.isEmpty()) {
            return unidentified;
        } else {
            return (UnidentifiedStopEntry) res.get();
        }
    }
}
