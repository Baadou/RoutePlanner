package fr.u_paris.gla.tuktuk.idfm;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

import fr.u_paris.gla.tuktuk.idfm.TraceEntry.TraceType;
import fr.u_paris.gla.tuktuk.utils.GPS;
import fr.u_paris.gla.tuktuk.utils.StopTools;

	
public class Path implements Iterable<StopEntry> {
    private static final Logger logger =Logger.getLogger(TraceEntry.class.getName());

	private List<StopEntry> stops=new ArrayList<> ();
    private  Duration totalTravelTime=null;
    private List<Duration> travelDurations=null;
    private List<LocalTime> timeTable=new ArrayList<>();

	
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
	
	public String toString() {
		String p="";
		for (int i=0;i<stops.size();i++) {
			if(i==0) {
				p+=stops.get(i);
			}else {
				p+="->"+stops.get(i);
			}
			
		}
		return p;
	}
	
	private static double calculArrivedTime(double latitude1, double longitude1,
            double latitude2, double longitude2,TraceType type) {

        double distance = GPS.distance(latitude1, longitude1, latitude2, longitude2);
        double timeInHour= StopTools.distanceToTime(distance, type.max_speed);
        return timeInHour;
        

    }
	
	public void setTime(LocalTime firstPassing,TraceType type) {
		if(travelDurations==null) {
			travelDurations=new ArrayList<>();
			this.timeTable.add(LocalTime.of(0, 0));
			for(int i=1;i<stops.size();i++) {
				this.timeTable.add(LocalTime.of(0, 0));
				StopEntry prec=stops.get(i-1);	
				StopEntry current=stops.get(i);
				long travelDurationSeconds=Math.round(calculArrivedTime(prec.latitude,prec.longitude,current.latitude,current.longitude,type)* 3600 );
				travelDurations.add(Duration.ofSeconds(travelDurationSeconds));
			}
			
		}
		this.timeTable.set(0, firstPassing);
		
		
		for(int i=1;i<stops.size();i++) {
			StopEntry prec=stops.get(i-1);	
			StopEntry current=stops.get(i);
			Duration travelDuration=this.travelDurations.get(i-1);
			this.timeTable.set(i, this.timeTable.get(i-1).plusSeconds(travelDuration.getSeconds()));
		}
	}
	
	public Duration getTotalTraveledTime() {
		if(totalTravelTime==null) {
			totalTravelTime=Duration.ofSeconds(0);
			for(Duration d: travelDurations) {
				totalTravelTime=totalTravelTime.plus(d);
			}
		}
		return totalTravelTime;
	}
	
	public List<LocalTime> getTimeTable(){
		return new ArrayList<>(this.timeTable);
	}
	 	
	
}

	
	
