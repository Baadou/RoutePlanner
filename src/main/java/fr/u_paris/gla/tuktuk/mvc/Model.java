package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import fr.u_paris.gla.tuktuk.idfm.IDFAddressManager;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;
import fr.u_paris.gla.tuktuk.utils.SingleThread;

/**
 * Modèle de l'application selon le patron MVC.
 * Gère les données de l'application, le calcul d'itinéraire et les événements
 * de changement d'état.
 */
public final class Model {
    private PropertyChangeSupport support;
    private static Itinerary itinerary;

    private String travelTime;

    private SingleThread pathThread = new SingleThread();
    private SingleThread completionThread = new SingleThread();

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

    private void setPaths(List<List<Itinerary.PathState>> path) {
        support.firePropertyChange(Controller.PATHS_PROPERTY, null, path);
    }

    private void setLoading(boolean loading) {
        support.firePropertyChange(Controller.LOADING_PROPERTY, !loading, loading);
    }

    private void setStartCompletions(List<Suggestion> startCompletions) {
        support.firePropertyChange(Controller.START_COMPLETIONS_PROPERTY, null, startCompletions);
    }

    private void setEndCompletions(List<Suggestion> endCompletions) {
        support.firePropertyChange(Controller.END_COMPLETIONS_PROPERTY, null, endCompletions);
    }


    /**
     * Met à jour l'itinéraire entre deux points (nom de station ou adresse).
     * Utilise les coordonnées GPS si nécessaire.
     * 
     * @param start nom ou adresse de départ
     * @param end   nom ou adresse d’arrivée
     */
    public void updatePath(LocationInput start, LocationInput end) {
        pathThread.setTask(() -> {
            setLoading(true);
            StopEntry startEntry = resolveInputToStop(start, true);
            StopEntry endEntry = resolveInputToStop(end, false);

            if (startEntry == null || endEntry == null) {
                setPaths(List.of());
                setLoading(false);
                return;
            }

            // Appel à Dijkstra
            List<PathState> candidates = itinerary.dijkstraShortestPath(startEntry, endEntry);
            if (Thread.interrupted()) return;

            if (candidates == null || candidates.isEmpty()) {
                setPaths(List.of());
                setLoading(false);
                return;
            }

            List<List<PathState>> allFullPaths = new ArrayList<>();
            for (PathState endState : candidates) {
                allFullPaths.add(itinerary.finalStatetoFullPath(endState));
            }

            if (Thread.interrupted()) return;
            setPaths(allFullPaths);
            setLoading(false);

            // Suppression des stations temporaires
            if (startEntry.lname.startsWith("TEMPORARY")) {
                itinerary.removeTemporaryStop(startEntry);
            }
            if (endEntry.lname.startsWith("TEMPORARY")) {
                itinerary.removeTemporaryStop(endEntry);
            }
        });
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
    private StopEntry resolveInputToStop(LocationInput input, boolean isStart) {
        if (input instanceof LocationInput.SuggestionInput suggestion) {
            if (suggestion.suggestion() instanceof Suggestion.Station station) {
                return station.entry();
            } else if (suggestion.suggestion() instanceof Suggestion.Address address) {
                return itinerary.addTemporaryStop(address.address().latitude(),
                                                  address.address().longitude(),
                                                  "TEMPORARY_" + (isStart ? "START" : "END"));
            } else {
                throw new RuntimeException("Model::resolveInputToStop: unknown suggestion " + suggestion);
            }
        } else if (input instanceof LocationInput.UserInput userInput) {
            List<StopEntry> candidates = itinerary.findStopsStartingWith(userInput.value());
            StopEntry entry = candidates.isEmpty() ? null : candidates.get(0);
            if (entry != null)
                return entry;

            try {
                double[] coords = IDFAddressManager.getCoordsFromAddress(userInput.value());
                System.out.printf("Coordonnées de %s : (%f, %f)\n", isStart ? "départ" : "destination", coords[0],
                                  coords[1]);
                StopEntry temporary = itinerary.addTemporaryStop(coords[0], coords[1],
                                                                 "TEMPORARY_" + (isStart ? "START" : "END"));
                return temporary;
            } catch (Exception e) {
                System.err.println("Erreur lors de la résolution de l'adresse : " + input);
                return null;
            }
        } else {
            throw new RuntimeException("Model::resolveInputToStop: unknown locationInput " + input);
        }
    }

    /**
     * Met à jour les suggestions pour le champ de départ.
     * 
     * @param startInput la saisie utilisateur
     */
    public void updateStartInput(String startInput) {

        completionThread.setTask(() -> getCompletions(startInput, this::setStartCompletions));
    }

    /**
     * Met à jour les suggestions pour le champ d’arrivée.
     * 
     * @param endInput la saisie utilisateur
     */
    public void updateEndInput(String endInput) {
        completionThread.setTask(() -> getCompletions(endInput, this::setEndCompletions));
    }

    /**
     * Fournit les suggestions (stations ou adresses) à partir d’un texte.
     * 
     * @param input texte saisi
     * @param setCompletions callabck pour mettre à jour les suggestions
     */
    private void getCompletions(String input, Consumer<List<Suggestion>> setCompletions) {
        if (input.isBlank()) {
            setCompletions.accept(List.of());
            return;
        }

        input = input.trim().toLowerCase();
        List<StopEntry> stations = itinerary.getAllStops();
        var completions = new ArrayList<Suggestion>();

        setCompletions.accept(completions);

        outer: for (StopEntry station : stations) {
            if (!station.lname.toLowerCase().startsWith(input)) 
                continue;

            // Récupère map ligne,type pour une station
            Map<String, String> lineTypes = itinerary.getLineAtStop(station);

            if (lineTypes.isEmpty()) {
                // pas de ligne pas de suggestion
                continue;
            }
            // une suggestion par ligne
            for (var entry : lineTypes.entrySet()) { //EntrySet idéal parcours d'une map pour accéder directement à la clé et la valeur
                    String line = entry.getKey();
                    String typeTransport = entry.getValue();
                    completions.add(new Suggestion.Station(station, line, typeTransport));
                    if (completions.size() >= 10) break outer;
            }

            if (Thread.interrupted()) return;
            setCompletions.accept(completions);
        }
        try {
            var addressSuggestions = IDFAddressManager.getAddressSuggestions(input, 20 - completions.size());
            if (addressSuggestions != null) {
                for (var address : addressSuggestions) {
                    completions.add(new Suggestion.Address(address));
                }
            }

            if (Thread.interrupted()) return;
            setCompletions.accept(completions);
        } catch (IOException e) {
            System.err.println("Erreur récupération suggestions d’adresses : " + e.getMessage());
        }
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
