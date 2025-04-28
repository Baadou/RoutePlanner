/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import fr.u_paris.gla.tuktuk.utils.GPS;

/**
 * A transport stop with unidentified name and potential candidates as to their
 * real value.
 * 
 * @author Emmanuel Bigeon
 */
public final class UnidentifiedStopEntry extends StopEntry {
	private  static HashSet<UnidentifiedStopEntry> unknownStops=new HashSet<>();
    private List<StopEntry> candidates = new ArrayList<>();

    /**
     * Create the stop
     * 
     * @param longitude
     * @param latitude
     */
    private UnidentifiedStopEntry(double latitude, double longitude) {
    	super("Unidentified", latitude, longitude); //$NON-NLS-1$
    }

    @Override
    public String toString() {
        return MessageFormat.format("UnidentifiedStop [candidates={0}]",this.candidates); //$NON-NLS-1$
    }

    /**
     * Get the most likely choice for the stop
     * 
     * @return the most likely candidate
     */
    public StopEntry resolve() {
        if (candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() == 1) {
            return new StopEntry(candidates.get(0));
        }
        Collections.sort(candidates, (s1, s2) -> Double.compare(
                GPS.distance(latitude, longitude, s1.latitude, s1.longitude),
                GPS.distance(latitude, longitude, s2.latitude, s2.longitude)));

        return new StopEntry(candidates.get(0));
    }

    /**
     * Add a candidate.
     * 
     * @param entry the candidate
     */
    public void addCandidate(StopEntry entry) {
        candidates.add(entry);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!super.equals(obj))
            return false;
        if (getClass() != obj.getClass())
            return false;
       
        UnidentifiedStopEntry other = (UnidentifiedStopEntry) obj;
        if(other.latitude!=this.latitude || other.longitude!=this.longitude ) {
        	return false;
        }
        return Objects.equals(candidates, other.candidates);
    }
    
    public static UnidentifiedStopEntry  createuidentified(double latitude, double longitude) {
    	for (UnidentifiedStopEntry unknown : unknownStops) {
    		if(unknown.latitude==latitude && unknown.longitude==longitude ) {
    			return unknown;
    		}
    	}
    	UnidentifiedStopEntry unknownnew=new UnidentifiedStopEntry(latitude,longitude);
    	unknownStops.add(unknownnew);
    	return unknownnew;
    }
    
    public static void cleanFactory() {
    	unknownStops.clear();
    }

}
