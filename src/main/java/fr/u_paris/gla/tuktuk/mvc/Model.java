package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import fr.u_paris.gla.tuktuk.idfm.IDFAddressManager;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

/**
 * Modèle de l'application selon le patron MVC.
 * Gère les données, le calcul d'itinéraires, les suggestions
 * et la notification des changements d'état aux écouteurs.
 */
public final class Model {
    private List<PathState> path;
    private boolean loading;
    private List<Suggestion> startCompletions;
    private List<Suggestion> endCompletions;
    private PropertyChangeSupport support;
    private static Itinerary itinerary;
    private String travelTime;

    /**
     * Initialise le modèle, crée le support de notification
     * et charge la carte des stations depuis le fichier.
     */
    public Model() {
        support = new PropertyChangeSupport(this);
        itinerary = new Itinerary();
        itinerary.parseFile("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt", "");
    }

    /**
     * Retourne l'objet Itinerary partagé.
     *
     * @return instance d'Itinerary
     */
    public static Itinerary getItinerary() {
        return itinerary;
    }

    /**
     * Enregistre un écouteur pour les changements de propriété.
     *
     * @param listener l'écouteur à ajouter
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Retire un écouteur des changements de propriété.
     *
     * @param listener l'écouteur à retirer
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    /**
     * Met à jour la propriété 'path' et notifie les écouteurs.
     *
     * @param path nouvelle liste de chemins
     */
    private void setPath(List<Itinerary.PathState> path) {
        support.firePropertyChange(Controller.PATH_PROPERTY, this.path, path);
        this.path = path;
    }

    /**
     * Met à jour la propriété 'loading' et notifie les écouteurs.
     *
     * @param loading nouvel état de chargement
     */
    private void setLoading(boolean loading) {
        support.firePropertyChange(Controller.LOADING_PROPERTY, this.loading, loading);
        this.loading = loading;
    }

    /**
     * Met à jour la liste des suggestions du champ de départ
     * et notifie les écouteurs.
     *
     * @param startCompletions nouvelles suggestions
     */
    private void setStartCompletions(List<Suggestion> startCompletions) {
        support.firePropertyChange(Controller.START_COMPLETIONS_PROPERTY, this.startCompletions, startCompletions);
        this.startCompletions = startCompletions;
    }

    /**
     * Met à jour la liste des suggestions du champ d'arrivée
     * et notifie les écouteurs.
     *
     * @param endCompletions nouvelles suggestions
     */
    private void setEndCompletions(List<Suggestion> endCompletions) {
        support.firePropertyChange(Controller.END_COMPLETIONS_PROPERTY, this.endCompletions, endCompletions);
        this.endCompletions = endCompletions;
    }

    /**
     * Calcule et met à jour l'itinéraire entre deux points, qui
     * peuvent être des stations (format "nom | ligne") ou des adresses.
     * Les résultats sont limités aux 5 meilleurs chemins distincts.
     *
     * @param start nom ou adresse de départ
     * @param end   nom ou adresse d'arrivée
     */
    public void updatePath(String start, String end) {
        setLoading(true);

        System.out.println("Début de la recherche d'itinéraire entre " + start + " et " + end);

        boolean isStartStation = start.contains("|");
        boolean isEndStation = end.contains("|");
        StopEntry startEntry;
        StopEntry endEntry;

        if (isStartStation) {
            String[] startParts = start.split(" \\| ");
            if (startParts.length < 2) {
                System.err.println("Format invalide pour la station de départ : " + start);
                setPath(List.of());
                setLoading(false);
                return;
            }
            startEntry = itinerary.findStopWithNameAndLine(startParts[0].trim(), startParts[1].trim());
            System.out.println("Station de départ : " + startEntry);
        } else {
            startEntry = resolveInputToStop(start);
            System.out.println("Adresse de départ : " + startEntry);
        }

        if (isEndStation) {
            String[] endParts = end.split("\\|");
            if (endParts.length < 2) {
                System.err.println("Format invalide pour la station d'arrivée : " + end);
                setPath(List.of());
                setLoading(false);
                return;
            }
            endEntry = itinerary.findStopWithNameAndLine(endParts[0].trim(), endParts[1].trim());
            System.out.println("Station d'arrivée : " + endEntry);
        } else {
            endEntry = resolveInputToStop(end);
            System.out.println("Adresse d'arrivée : " + endEntry);
        }

        if (startEntry == null || endEntry == null) {
            System.err.println("Impossible de trouver les stations ou adresses correspondantes.");
            setPath(List.of());
            setLoading(false);
            return;
        }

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

        if (startEntry.lname.startsWith("Adresse")) {
            itinerary.removeTemporaryStop(startEntry);
        }
        if (endEntry.lname.startsWith("Adresse")) {
            itinerary.removeTemporaryStop(endEntry);
        }
    }

    /**
     * Résout une saisie (station ou adresse) en une StopEntry valide.
     * Pour une adresse, crée un arrêt temporaire relié aux stations proches.
     *
     * @param input texte saisi par l'utilisateur
     * @return StopEntry correspondant ou null si introuvable
     */
    private StopEntry resolveInputToStop(String input) {
        if (input.matches(".+_\\(.+,.+\\)$")) {
            try {
                int idxCoordsStart = input.lastIndexOf('(');
                int idxCoordsEnd = input.lastIndexOf(')');
                String coordPart = input.substring(idxCoordsStart + 1, idxCoordsEnd);
                String[] parts = coordPart.split(",");
                double lat = Double.parseDouble(parts[0].trim());
                double lon = Double.parseDouble(parts[1].trim());
                String name = input.substring(0, idxCoordsStart - 1)
                        .replace('_', ' ')
                        .trim();
                return itinerary.addTemporaryStop(lat, lon, "Adresse : " + name);
            } catch (Exception e) {
                System.err.println("Erreur lors de l'extraction des coordonnées : " + e.getMessage());
                return null;
            }
        }
        List<StopEntry> candidates = itinerary.findStopsStartingWith(input);
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    /**
     * Met à jour les suggestions pour le champ de départ
     * en fonction du texte saisi.
     *
     * @param startInput saisie utilisateur
     */
    public void updateStartInput(String startInput) {
        setStartCompletions(getCompletions(startInput));
    }

    /**
     * Met à jour les suggestions pour le champ d'arrivée
     * en fonction du texte saisi.
     *
     * @param endInput saisie utilisateur
     */
    public void updateEndInput(String endInput) {
        setEndCompletions(getCompletions(endInput));
    }

    /**
     * Génère une liste de suggestions (stations ou adresses)
     * à partir du texte saisi.
     *
     * @param input texte saisi par l'utilisateur
     * @return liste de suggestions
     */
    private List<Suggestion> getCompletions(String input) {
        input = input.trim().toLowerCase();
        List<StopEntry> stations = itinerary.getAllStops();
        var completions = new ArrayList<Suggestion>();

        for (StopEntry station : stations) {
            if (!station.lname.toLowerCase().startsWith(input))
                continue;
            Map<String, String> lineTypes = itinerary.getLineAtStop(station);
            if (lineTypes.isEmpty())
                continue;
            for (var entry : lineTypes.entrySet()) {
                completions.add(new Suggestion(
                        Suggestion.Type.STATION,
                        station,
                        station.lname,
                        entry.getKey(),
                        entry.getValue()));
            }
            if (completions.size() >= 10)
                break;
        }

        try {
            var addressSuggestions = IDFAddressManager.getAddressSuggestions(input, IDFAddressManager.CSV_PATH);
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
     * Retourne le temps total de trajet formaté.
     *
     * @return chaîne représentant le temps de trajet
     */
    public String getTravelTime() {
        return travelTime;
    }

    /**
     * Recharge la carte des stations en relisant le fichier de données.
     */
    public void updatestationMap() {
        Model.itinerary.parseFile("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt", "");
    }
}
