package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import fr.u_paris.gla.tuktuk.idfm.IDFAddressManager;
import fr.u_paris.gla.tuktuk.idfm.IDFMNetworkExtractor;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.OpenRouteService;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;

/** An application model following the MVC pattern */
public final class Model {
    private List<StopEntry> path;
    private boolean loading;
    private List<Suggestion> startCompletions;
    private List<Suggestion> endCompletions;

    private PropertyChangeSupport support;
    private Itinerary itinerary;

    public Model() {
        support = new PropertyChangeSupport(this);
        itinerary = new Itinerary();
        IDFMNetworkExtractor.extractIDFM("src/main/java/fr/u_paris/gla/tuktuk/idfm/test.txt");
        itinerary.parseFile("src/main/java/fr/u_paris/gla/tuktuk/idfm/test.txt", "");
    }

    /**
     * Add a PropertyChangeListener to the listener list.
     *
     * @see java.beans.PropertyChangeSupport#addPropertyChangeListener
     *
     * @param listener The PropertyChangeListener to be added
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Remove a PropertyChangeListener from the listener list.
     *
     * @see java.beans.PropertyChangeSupport#removePropertyChangeListener
     *
     * @param listener The PropertyChangeListener to be removed
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    private void setPath(List<StopEntry> path) {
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
     * @param start the starting station name
     * @param end   the destination station name
     * Update the current path.
     * The change is broadcasted to the listener list
     */
    public void updatePath(String start, String end) {
        setLoading(true);
    
        // Get the starting station :
        StopEntry startEntry = itinerary.getStopEntry(start);
        if (startEntry == null) { // it's not a station name but an address
            try {
                double[] coords = IDFAddressManager.getCoordsFromAddress(start);
                double latitude = coords[0];
                double longitude = coords[1];
                System.out.printf("Coordonnées de départ (latitude, longitude) : (%f, %f)\n", latitude, longitude);
    
                startEntry = OpenRouteService.findNearestStop(IDFMNetworkExtractor.getAllStops(), latitude, longitude);
                if (startEntry == null) {
                    System.err.printf("No starting station found for the address : %s\n", start);
                    setPath(List.of());
                    setLoading(false);
                    return;
                }
    
                // Get the existing instance in the adjacency graph
                startEntry = itinerary.getStopEntry(startEntry.lname);
                if (startEntry == null) {
                    System.err.printf("Starting Station no found in the graph.\n");
                    setPath(List.of());
                    setLoading(false);
                    return;
                }
                System.out.println("The nearest station found : " + startEntry.lname);
            } catch (Exception e) {
                System.err.printf("Error starting station : %s\n", start);
                setPath(List.of());
                setLoading(false);
                return;
            }
        }
    
        // Get the ending station :
        StopEntry endEntry = itinerary.getStopEntry(end);
        if (endEntry == null) {
            try {
                double[] coords = IDFAddressManager.getCoordsFromAddress(end);
                double latitude = coords[0];
                double longitude = coords[1];
                System.out.printf("Coordonnées de destination (latitude, longitude) : (%f, %f)\n", latitude, longitude);
    
                endEntry = OpenRouteService.findNearestStop(IDFMNetworkExtractor.getAllStops(), latitude, longitude);
                if (endEntry == null) {
                    System.err.printf("No ending station found for the address : %s\n", end);
                    setPath(List.of());
                    setLoading(false);
                    return;
                }
    
                // Récupérer l'instance existante dans le graphe d'adjacence
                endEntry = itinerary.getStopEntry(endEntry.lname);
                if (endEntry == null) {
                    System.err.printf("Ending Station no found in the graph.\n", end);
                    setPath(List.of());
                    setLoading(false);
                    return;
                }
    
                System.out.println("The nearest station found : " + endEntry.lname);
            } catch (Exception e) {
                System.err.printf("Error ending station : %s\n", end);
                setPath(List.of());
                setLoading(false);
                return;
            }
        }
    
        // Calculate the path :
        List<StopEntry> calculatedPath = itinerary.dijkstraShortestPath(startEntry, endEntry);
        if (calculatedPath == null || calculatedPath.isEmpty()) {
            System.err.println("No path found between " + startEntry.lname + " and " + endEntry.lname);
            setPath(List.of());
            setLoading(false);
            return;
        }
    
        setPath(calculatedPath);
        System.out.println("PATH FOUND : " + path);
        setLoading(false);
    }

    /**
     * @return 
     */
    public void updateStartInput(String startInput) {
        setStartCompletions(getCompletions(startInput));
    }

    public void updateEndInput(String endInput) {
        setEndCompletions(getCompletions(endInput));
    }

    /**
     * @param input the input string
     * @return a list of suggestions
     */
    private List<Suggestion> getCompletions(String input) {
        input = input.trim().toLowerCase();
        var stations = itinerary.getStations();
        var completions = new ArrayList<Suggestion>();
    
        // Stations suggestions
        for (var station : stations) {
            if (station.toLowerCase().startsWith(input)) {
                var stop = itinerary.getStopEntry(station);
                completions.add(new Suggestion(Suggestion.Type.STATION, stop, stop.lname));
                if (completions.size() > 10) break; // Limit of 10 suggestions
            }
        }
    
        // Addresses suggestions
        try {
            var addressSuggestions = IDFAddressManager.getAddressSuggestions(input);
            for (var address : addressSuggestions) {
                completions.add(new Suggestion(Suggestion.Type.ADDRESS, null, address));
                if (completions.size() >= 20) break; // Limit of 20 suggestions
            }
        } catch (IOException e) {
            System.err.println("Error suggestions address" + e.getMessage());
        }
    
        return completions;
    }


}
