package fr.u_paris.gla.tuktuk.idfm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

	
public class Path implements Iterable<StopEntry> {
	private List<StopEntry> stops=new ArrayList<> ();
    private static final Logger logger =Logger.getLogger(TraceEntry.class.getName());

	
	public Path(List<StopEntry> l) {
		this.stops=Objects.requireNonNull(l, "La liste de stops ne peut pas être nulle");
	}
	public StopEntry getStop(int index) {
		if(index<stops.size()) return stops.get(index);
		return null;
	}
	public void setStop(int index ,StopEntry s) {
		if(index<stops.size() && s!=null) {
			stops.set(index, s);
		}else {
			logger.warning("Impossible de définir l'arrêt : index invalide ou StopEntry null");
		}
	}
	public void clean() {
		StopEntry last = null;
		List<StopEntry> cleanned=new ArrayList<>();
        for (StopEntry s:stops) {
            if (!s.equals(last)) {
                cleanned.add(s);
            }else {
            	logger.info("[CLEAN] doublon consécutif supprimé dans path " + s.lname);
            }
            last = s;
        }
        stops.clear();
        stops=cleanned;
        
	}

	public boolean hasLoop() {
		Set<StopEntry> vus = new HashSet<>();
		for(StopEntry d :this.stops) {
			if(!vus.add(d)) {
				return true;
			}
			
		}
		return false;
	}
	@Override
	public Iterator<StopEntry> iterator(){
		return stops.iterator();
	}
	
	public int getSize() {
		return stops.size();
	}
	
	
}

	
	
