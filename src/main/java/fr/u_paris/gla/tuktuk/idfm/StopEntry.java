/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.util.Objects;
import java.time.LocalDateTime;
import java.time.LocalTime;

import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.utils.GPS;

/**
 * A transport stop data.
 * 
 * @author Emmanuel Bigeon
 */
public class StopEntry implements Comparable<StopEntry> {
    public final String lname;
    public final double longitude;
    public final double latitude;

    private LocalTime departTime1 = null;
    private LocalTime departTime2 = null;


    private TraceEntry trace;

    /**
     * Create the stop
     * 
     * @param lname
     * @param longitude
     * @param latitude
     */
    public StopEntry(String lname, double latitude, double longitude) {
        super();
        this.lname = lname;
        this.longitude = longitude;
        this.latitude = latitude;
    }

    public StopEntry(StopEntry stop) {
        super();
        this.lname = stop.lname;
        this.latitude = stop.latitude;
        this.longitude = stop.longitude;

    }

    @Override
    public String toString() {
        return MessageFormat.format("{0} [{1}, {2}]", this.lname, this.latitude, //$NON-NLS-1$
                this.longitude);
    }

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

    @Override
    public int hashCode() {
        return Objects.hash(latitude, lname, longitude);
    }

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

    public void setTime1(LocalTime t) {
        departTime1 = t;
    }
    public void setTime2(LocalTime t) {
        departTime2 = t;
    }
    
    public LocalTime getTime1() {
    	return departTime1;
    }
    
    public LocalTime getTime2() {
    	return departTime2;
    }
  
    public void setTrace(TraceEntry trace) {
        this.trace = trace;
    }
}
