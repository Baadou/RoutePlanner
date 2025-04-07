/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.util.Objects;
import java.time.LocalDateTime;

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

    private LocalDateTime departTime = null;
    private LocalDateTime firsTime = null;
    private LocalDateTime finDateTime = null;

    private StopEntry precStop = null;

    private int frequence = 0;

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

    public void setTime(LocalDateTime t, LocalDateTime end, int freq) {
        this.frequence = freq;
        firsTime = t;
        departTime = t;
        finDateTime = end;
    }

    private static LocalDateTime calculArrivedTime(double latitude1, double longitude1,
            double latitude2, double longitude2, LocalDateTime precDepartDateTime,
            int speed, double acceleration, TraceEntry trace) {

        double distance = GPS.distance(latitude1, longitude1, latitude2, longitude2);
        long duration = NetworkFormat.estimateTravelSeconds(distance, trace.getTypeTrace());
        return precDepartDateTime.plusSeconds(duration);

    }

    public LocalDateTime getTime() {
        if (precStop == null) {
            int i = 1;
            while (departTime.isBefore(LocalDateTime.now())) {
                i = i * 2;
                departTime = departTime.plusMinutes(frequence * i);
                if (departTime.isBefore(this.finDateTime)) {
                    departTime = firsTime.plusDays(1);
                    break;
                }

            }
        } else {

            if (departTime == null || departTime.isBefore(LocalDateTime.now())) {

                LocalDateTime starttime = precStop.getTime();
                departTime = calculArrivedTime(precStop.latitude, precStop.longitude, latitude, longitude, starttime,
                        trace.type.max_speed, trace.type.acceleration, trace);
            }

        }

        return departTime;

    }

    /**
     * @par
     */

    public void setPrec(StopEntry prec) {
        if (prec == this) {
            throw new IllegalArgumentException("Un Stop ne peut pas être son propre précédent");
        }
        this.precStop = prec;
    }

    public void setTrace(TraceEntry trace) {
        this.trace = trace;
    }
}
