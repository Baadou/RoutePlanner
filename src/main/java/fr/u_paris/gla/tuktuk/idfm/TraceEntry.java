/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collector;
import java.util.stream.Collectors;
/** Representation of a transport line
 * 
 * @author Emmanuel Bigeon */
public final class TraceEntry {
    public final String           lname;
    private List<List<StopEntry>> paths = new ArrayList<>();

    /** Create a transport line.
     * 
     * @param lname the name of the line */
    public TraceEntry(String lname) {
        super();
        this.lname = lname;
    }

    // FIXME list of lists are bad practice in direct access...
    /** @return the list of paths */

    /* note Map ??? pour plutard remplir l'horaire */
    /* 
    public List<StopEntry[]> getPaths() {
        return paths.stream()
                    .map(path->path.toArray(new StopEntry[path.size()]))
                    .collect(Collectors.toList());
       
            
    }*/

    public List<List<StopEntry>> getPaths() {
        return new ArrayList<>(paths);
       
            
    }

    public void addPath(List<StopEntry> path) {
        paths.add(new ArrayList<>(path));
    }

   
}
