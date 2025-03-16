/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.math.BigDecimal;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

import fr.u_paris.gla.tuktuk.utils.GPS;

/** A transport stop data.
 * 
 * @author Emmanuel Bigeon */
public class StopEntry implements Comparable<StopEntry> {
    public final String lname;
    public final double longitude;
    public final double latitude;

    private LocalDateTime departTime=null;
    private LocalDateTime firsTime=null;
    private LocalDateTime finDateTime=null;

    private StopEntry precStop=null;

    private int frequence=0;
    

    /** Create the stop
     * 
     * @param lname
     * @param longitude
     * @param latitude */
    public StopEntry(String lname, double longitude, double latitude) {
        super();
        this.lname = lname;
        this.longitude = longitude;
        this.latitude = latitude;
    }

    @Override
    public String toString() {
        return MessageFormat.format("{0} [{1}, {2}]", this.lname, this.longitude, //$NON-NLS-1$
                this.latitude);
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

    public void setTime(LocalDateTime t,LocalDateTime end,int freq){
        this.frequence=freq;
        firsTime=t;
        departTime=t;
        finDateTime=end;
    }

    public LocalDateTime getTime(){
        if(precStop==null){
            while(departTime.isAfter(LocalDateTime.now())){
                LocalDateTime temp=departTime.plusMinutes(frequence);
                if(temp.isAfter(finDateTime)){
                    firsTime=firsTime.plusDays(1);
                    finDateTime=finDateTime.plusDays(1);
                    departTime=firsTime;
                    
                }
            }
        }else{

            if(departTime==null || departTime.isAfter(LocalDateTime.now())){

                double distance=GPS.distance(precStop.latitude, precStop.longitude, this.latitude, this.longitude);
                long duration=(long) (Math.ceil(CSVStreamProvider.distanceToTime(distance)* 3600));
                departTime=precStop.getTime().plusSeconds(duration);
            
            }

        }

        return departTime;
        
        
    }
}
