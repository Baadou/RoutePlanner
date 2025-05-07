package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.u_paris.gla.tuktuk.idfm.IDFAddressManager;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

/**
 * Modèle de l'application selon le patron MVC.
 * Gère les données de l'application, le calcul d'itinéraire et les événements
 * de changement d'état.
 */
public final class Model {
    private List<PathState> path;
    private boolean loading;
    private List<Suggestion> startCompletions;
    private List<Suggestion> endCompletions;

    private PropertyChangeSupport support;
    private static Itinerary itinerary;

    private String travelTime;

    public Model() {
        support = new PropertyChangeSupport(this);
        itinerary = new Itinerary();
        itinerary.parseFile("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt", "");
    }

    public static Itinerary getItinerary() {
        return itinerary;
    }

    /**
     * Ajoute un écouteur aux changements de propriétés.
     * 
     * @param listener l'écouteur à enregistrer
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Supprime un écouteur des changements de propriétés.
     * 
     * @param listener l'écouteur à retirer
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    private void setPath(List<Itinerary.PathState> path) {
        support.firePropertyChange(Controller.PATH_PROPERTY, this.path, path);
        this.path = path;
    }

    private void setLoading(boolean loading) {
        support.firePropertyChange(Controller.LOADING_PROPERTY, this.loading, loading);
        this.loading = loading;
    }

    private void setStartCompletions(List<Suggestion> startCompletions) {
        support.firePropertyChange(Controller.START_COMPLETIONS_PROPERTY, this.startCompletions, startCompletions);
        this.startCompletions = startCompletions;
    }

    private void setEndCompletions(List<Suggestion> endCompletions) {
        support.firePropertyChange(Controller.END_COMPLETIONS_PROPERTY, this.endCompletions, endCompletions);
        this.endCompletions = endCompletions;
    }

    /**
     * Met à jour l'itinéraire entre deux points (nom de station ou adresse).
     * Utilise les coordonnées GPS si nécessaire.
     * 
     * @param start nom ou adresse de départ
     * @param end   nom ou adresse d’arrivée
     */
    public void updatePath(String start, String end) {
        setLoading(true);
        StopEntry startEntry = resolveInputToStop(start);
        StopEntry endEntry = resolveInputToStop(end);

        if (startEntry == null || endEntry == null) {
            setPath(List.of());
            setLoading(false);
            return;
        }

        // Appel à Dijkstra
        List<PathState> candidates = itinerary.findTopKDistinctPaths(startEntry, endEntry, 5);
        if (candidates == null || candidates.isEmpty()) {
            support.firePropertyChange(Controller.PATH_PROPERTY, this.path, List.<List<PathState>>of());
            setLoading(false);
            return;
        }

        List<List<PathState>> allFullPaths = new ArrayList<>();
        for (PathState endState : candidates) {
            allFullPaths.add(itinerary.finalStatetoFullPath(endState));
        }

        support.firePropertyChange(Controller.PATH_PROPERTY, this.path, allFullPaths);
        setLoading(false);

        // Suppression des stations temporaires
        if (startEntry.lname.startsWith("Adresse")) {
            itinerary.removeTemporaryStop(startEntry);
        }
        if (endEntry.lname.startsWith("Adresse")) {
            itinerary.removeTemporaryStop(endEntry);
        }
    }

    /**
     * Résout un nom d’arrêt ou une adresse en une StopEntry valide.
     * Si une adresse est fournie, une station temporaire est créée et reliée aux
     * arrêts à proximité.
     *
     * @param input   le nom ou l’adresse
     * @param isStart true si c’est pour le point de départ (log seulement)
     * @return StopEntry correspondante ou null
     */
    private StopEntry resolveInputToStop(String input) {
        // Si l'utilisateur a sélectionné une suggestion d'adresse avec coordonnées
        if (input.matches(".+_\\(.+,.+\\)$")) {
            try {
                // format : "Numero Rue_Ville_(lat,lon)"
                int idxCoordsStart = input.lastIndexOf('(');
                int idxCoordsEnd = input.lastIndexOf(')');

                String coordPart = input.substring(idxCoordsStart + 1, idxCoordsEnd);
                String[] parts = coordPart.split(",");
                double lat = Double.parseDouble(parts[0].trim());
                double lon = Double.parseDouble(parts[1].trim());

                String name = input.substring(0, idxCoordsStart - 1).replace('_', ' ').trim();

                return itinerary.addTemporaryStop(lat, lon, "Adresse : " + name);
            } catch (Exception e) {
                System.err.println("Erreur lors de l'extraction des coordonnées : " + e.getMessage());
                return null;
            }
        }

        // Sinon : nom de station ?
        List<StopEntry> candidates = itinerary.findStopsStartingWith(input);
        if (!candidates.isEmpty()) {
            return candidates.get(0);
        } else {
            return null;
        }
    }

    /**
     * Met à jour les suggestions pour le champ de départ.
     * 
     * @param startInput la saisie utilisateur
     */
    public void updateStartInput(String startInput) {

        setStartCompletions(getCompletions(startInput));
    }

    /**
     * Met à jour les suggestions pour le champ d’arrivée.
     * 
     * @param endInput la saisie utilisateur
     */
    public void updateEndInput(String endInput) {
        setEndCompletions(getCompletions(endInput));
    }

    /**
     * Fournit les suggestions (stations ou adresses) à partir d’un texte.
     * 
     * @param input texte saisi
     * @return suggestions de complétion
     */
    private List<Suggestion> getCompletions(String input) {
        input = input.trim().toLowerCase();
        List<StopEntry> stations = itinerary.getAllStops();
        var completions = new ArrayList<Suggestion>();

        for (StopEntry station : stations) {
            if (!station.lname.toLowerCase().startsWith(input))
                continue;

            // Récupère map ligne,type pour une station
            Map<String, String> lineTypes = itinerary.getLineAtStop(station);

            if (lineTypes.isEmpty()) {
                // pas de ligne pas de suggestion
                continue;
            }
            // une suggestion par ligne
            for (var entry : lineTypes.entrySet()) { // EntrySet idéal parcours d'une map pour accéder directement à la
                                                     // clé et la valeur
                String line = entry.getKey();
                String typeTransport = entry.getValue();
                completions.add(new Suggestion(Suggestion.Type.STATION, station, station.lname, line, typeTransport));
            }

            if (completions.size() >= 10)
                break;
        }
        try {
            var addressSuggestions = IDFAddressManager.getAddressSuggestions(input);
            if (addressSuggestions != null) {
                for (var address : addressSuggestions) {
                    completions.add(new Suggestion(Suggestion.Type.ADDRESS, null, address, null, null));
                    if (completions.size() >= 20)
                        break;
                }
            }
        } catch (IOException e) {
            System.err.println("Erreur récupération suggestions d’adresses : " + e.getMessage());
        }
        return completions;
    }

    /**
     * @return Temps total de trajet formaté
     */
    public String getTravelTime() {
        return travelTime;
    }

    private void setTravelTime(String travelTime) {
        support.firePropertyChange(Controller.TRAVEL_TIME_PROPERTY, this.travelTime, travelTime);
        this.travelTime = travelTime;
    }

    public void updatestationMap() {
        this.itinerary.parseFile("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt", "");
    }

}
