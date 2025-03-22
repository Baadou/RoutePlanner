/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
/** Representation of a transport line
 * 
 * @author Emmanuel Bigeon */
public final class TraceEntry {
    public final String           lname;
    private List<List<StopEntry>> paths = new ArrayList<>();
    private final TraceType type;

   

    /** Create a transport line.
     * 
     * @param lname the name of the line */
    public TraceEntry(String lname,String tracetype) {
        super();
        this.lname = lname;
        this.type=convertoTraceType(tracetype);
        //System.out.println("type "+type+", nom:"+lname);


    }

    private enum TraceType {

        BUS(10,LocalDateTime.of(LocalDate.now(),LocalTime.of(5,45)),LocalDateTime.of(LocalDate.now().plusDays(1) ,LocalTime.of(00,45))),
        METRO(5,LocalDateTime.of(LocalDate.now(),LocalTime.of(5,30)),LocalDateTime.of(LocalDate.now().plusDays(1) ,LocalTime.of(1,15))),
        TRAM(10,LocalDateTime.of(LocalDate.now(),LocalTime.of(5,00)),LocalDateTime.of(LocalDate.now().plusDays(1) ,LocalTime.of(1,0))),
        RAIL(15,LocalDateTime.of(LocalDate.now(),LocalTime.of(4,30)),LocalDateTime.of(LocalDate.now().plusDays(1) ,LocalTime.of(1,15))),
        FUNICULAR(20,LocalDateTime.of(LocalDate.now(),LocalTime.of(8,00)),LocalDateTime.of(LocalDate.now(),LocalTime.of(22,00)));




        public final int frequence;
        public final LocalDateTime firstpassing;
        public final LocalDateTime lastPassing;

        private TraceType(int frequence,LocalDateTime d, LocalDateTime e){
            this.frequence=frequence;
            this.firstpassing=d;
            this.lastPassing=e;
        }


        public String toString(){

            switch(this){
                case BUS: return "BUS";
                case TRAM : return "tram";
                case RAIL: return "RER";
                case FUNICULAR: return "Funicular";
                default : return "Metro";
    
            }

        }
        

    }


    private TraceType convertoTraceType(String type){

        switch(type){
            case "Bus": return TraceType.BUS;
            case "Tram" : return TraceType.TRAM;
            case "Rail": return TraceType.RAIL;
            case "Funicular": return TraceType.FUNICULAR;
            default : return TraceType.METRO;

        }

    }


     


    

    // FIXME list of lists are bad practice in direct access...
    /** @return the list of paths */

    /*public StopEntry[][] getPaths() {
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

    /**
     * @param void
     * All terminus stop will fill with first passing time 
     * need to be called before use traceEntry 
     */

    public void fillHoraire(){
        for(int i=0;i<paths.size();i++){
            List<StopEntry> l=paths.get(i);
            l.get(0).setTime(type.firstpassing.plusMinutes(i*60), type.lastPassing, type.frequence);
            for( int j=1;j<l.size();j++){
               l.get(j).setPrec(l.get(j-1));
            }
        }
    }

    public LocalDateTime lastPassing(){
        return this.type.lastPassing;
    }
   
}
