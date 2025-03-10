package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.concurrent.TimeUnit;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

/** An application model following the MVC pattern */
public final class Model {
    private Path path;
    private boolean loading;

    private PropertyChangeSupport support;

    public Model() {
        support = new PropertyChangeSupport(this);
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

    private void setPath(Path path) {
        support.firePropertyChange(Controller.PATH_PROPERTY, this.path, path);
        this.path = path;
    }

    private void setLoading(boolean loading) {
        support.firePropertyChange(Controller.LOADING_PROPERTY, this.loading, loading);
        this.loading = loading;
    }

    /**
     * Update the current path.
     * The change is broadcasted to the listener list
     */
    public void updatePath(String start, String end) {
        setLoading(true);
        // TODO: use the actual path finder once it exists
        // simulating a long process
        try {
            TimeUnit.SECONDS.sleep(5);
        } catch (Exception e) {
        }
        setPath(new Path(List.of(new StopEntry(start, 0, 0),
                new StopEntry("abc", 111, 111),
                new StopEntry("def", 222, 222),
                new StopEntry("hij", 333, 333),
                new StopEntry(end, 444, 444))));
        setLoading(false);
    }
}
