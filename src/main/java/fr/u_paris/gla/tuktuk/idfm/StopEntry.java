
package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;


/**
 * A transport stop data.
 * 
 * @author Emmanuel Bigeon
 */
public class StopEntry implements Comparable<StopEntry> {
    public final String lname;
    public final double longitude;
    public final double latitude;
    private Map<TraceEntry, List<Entry<StopEntry, Path>>> nextstops = new HashMap<>();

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

    public void setNextStop(StopEntry s, Path p, TraceEntry t) {
        this.nextstops.computeIfAbsent(t, key -> new ArrayList<>()).add(new AbstractMap.SimpleEntry<>(s, p));
    }

    public Entry<StopEntry,Path> getPathEntry(int indiceBuffurcation, TraceEntry t) {
        List<Entry<StopEntry, Path>> entries = nextstops.get(t);
        if (entries == null)
            return null;

        int index = indiceBuffurcation - 1; // si on veut un indice "humain" (1-based)
        System.out.println("taille entry "+entries.size());
        System.out.println("indicebuff "+indiceBuffurcation);
        if(indiceBuffurcation>entries.size()){
            if(entries.size()==1){
                StopEntry nextStop=entries.get(0).getKey();
                System.out.println("dans nextstop "+nextStop);

                return nextStop.getPathEntry(indiceBuffurcation, t);
            }else{
                return null;
            }
        }
        return entries.get(index);

    }

}
