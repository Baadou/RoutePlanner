package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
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
    private List<StopEntry> startCompletions;
    private List<StopEntry> endCompletions;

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

    private void setStartCompletions(List<StopEntry> startCompletions) {
        support.firePropertyChange(Controller.START_COMPLETIONS_PROPERTY, this.startCompletions, startCompletions);
        this.startCompletions = startCompletions;
    }

    private void setEndCompletions(List<StopEntry> endCompletions) {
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
        StopEntry startEntry = itinerary.getStopEntry(start.trim());
        if (startEntry == null) {
            // If not a station name, check if it's an address :
            try {
                double[] coords = IDFAddressManager.getCoordsFromAddress(start);
                double latitude = coords[1];
                double longitude = coords[0];
                System.out.println("Start coords: " + latitude + ", " + longitude);
                // Find the nearest station
                startEntry = OpenRouteService.findNearestStop(IDFMNetworkExtractor.getAllStops(), latitude, longitude);
                if (startEntry == null) {
                    System.err.printf("No station found for the starting address %s\n", start);
                    setPath(List.of());
                    setLoading(false);
                    return;
                }
            } catch (Exception e) {
                System.err.printf("Error starting address : %s\n", start);
                setPath(List.of());
                setLoading(false);
                return;
            }
        }

        StopEntry endEntry = itinerary.getStopEntry(end);
        if (endEntry == null) {
            try {
                double[] coords = IDFAddressManager.getCoordsFromAddress(end);
                double latitude = coords[1];
                double longitude = coords[0];

                endEntry = OpenRouteService.findNearestStop(IDFMNetworkExtractor.getAllStops(), latitude, longitude);
                System.out.println("End coords: " + latitude + ", " + longitude);
                if (endEntry == null) {
                    System.err.printf("No station found for the starting address : %s\n", end);
                    setPath(List.of());
                    setLoading(false);
                    return;
                }
            } catch (Exception e) {
                System.err.printf("Erreur ending address : %s\n", end);
                setPath(List.of());
                setLoading(false);
                return;
            }
        }

        setPath(itinerary.dijkstraShortestPath(startEntry, endEntry));
        setLoading(false);
    }


    public void updateStartInput(String startInput) {
        setStartCompletions(getCompletions(startInput));
    }

    public void updateEndInput(String endInput) {
        setEndCompletions(getCompletions(endInput));
    }

    private List<StopEntry> getCompletions(String input) {
        input = input.trim().toLowerCase();
        var stations = itinerary.getStations();

        var completions = new ArrayList<StopEntry>();

        for (var station : stations) {
            if (station.toLowerCase().startsWith(input)) {
                completions.add(itinerary.getStopEntry(station));

                if (completions.size() > 20) break;
            }
        }

        return completions;
    }
    


}
