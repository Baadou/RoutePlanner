/**
 * 
 */
package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import fr.u_paris.gla.tuktuk.idfm.TraceEntry.TraceType;
import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.utils.GPS;

public final class CSVStreamProvider {
    private static final NumberFormat GPS_FORMATTER            = NetworkFormat
            .getGPSFormatter();
    private static final NumberFormat MINUTES_SECOND_FORMATTER = NumberFormat
            .getInstance(Locale.ENGLISH);
    static {
        MINUTES_SECOND_FORMATTER.setMinimumIntegerDigits(2);
    }
    /** Number of seconds in a minute. */
    private static final int  SECONDS_IN_MINUTES = 60;
    private static final long SECONDS_IN_HOURS   = 3_600;
    // Magically chosen values
    /** Maximal speed in km/h */
    //private static final double MAX_SPEED             = 20;

    /* Distance to reach maximal speed in km */
    private static final double TWO_ACCELERATION_DISTANCE = 0.2;
    /* Waiting Time in a station */
    private static final double DWELL_TIME=30.0/3600.0;


    private static final int TRACE_TYPE_INDEX=7;
    private static final int DEPARTTIME_INDEX=8;



    private String[] line = new String[NetworkFormat.NUMBER_COLUMNS];

    private Iterator<TraceEntry>      currentTrace;
    private Iterator<List<StopEntry>> currentPath         = Collections.emptyIterator();
    private Iterator<StopEntry>       currentSegmentStart = Collections.emptyIterator();
    private Iterator<StopEntry>       currentSegmentEnd   = Collections.emptyIterator();
    Map<StopEntry, Set<StopEntry>>    lineSegments        = new HashMap<>();

    private StopEntry start = null;
    private StopEntry end   = null;

    private boolean hasNext = false;
    private boolean onNext  = false;




    
    private TraceEntry trace;

    /** Create the stream provider */
    public CSVStreamProvider(Iterator<TraceEntry> traces) {
        this.currentTrace = traces;
    }

    public boolean hasNext() {
        if (!this.onNext) {
            skipToNext();
        }
        return this.hasNext;
    }

    private void skipToNext() {
        if (this.onNext) {
            return;
        }
        while (!this.onNext) {
            if (!this.currentSegmentEnd.hasNext()) {
                skipToNextCandidatePath();
            }
            if (this.onNext) {
                return;
            }
            skipToNextNewSegment();
        }
    }

    private void skipToNextNewSegment() {
        do {
            this.start = this.currentSegmentStart.next();
            this.lineSegments.putIfAbsent(this.start, new HashSet<>());
            this.end = this.currentSegmentEnd.next();

        } while (this.lineSegments.get(this.start).contains(this.end)
                && this.currentSegmentEnd.hasNext());
        if (!this.lineSegments.get(this.start).contains(this.end)) {
            this.lineSegments.get(this.start).add(this.end);
            this.onNext = true;
            this.hasNext = true;
        }
    }

    /** Move the reading head of path to the next one that has at least two
     * elements */
    private void skipToNextCandidatePath() {
        currentSegmentStart = null;
        do {
            while (!this.currentPath.hasNext()) {
                if (!this.currentTrace.hasNext()) {
                    this.hasNext = false;
                    this.onNext = true;
                    return;

                }
                TraceEntry trace = this.currentTrace.next();
                this.trace=trace;
                this.currentPath = trace.getPaths().iterator();
                this.line[NetworkFormat.LINE_INDEX] = trace.lname;
                this.lineSegments.clear();
            }
            List<StopEntry> path = this.currentPath.next();
            this.currentSegmentEnd = path.iterator();
            if (this.currentSegmentEnd.hasNext()) {
                this.currentSegmentEnd.next();
                this.currentSegmentStart = path.iterator();
            }
        } while (currentSegmentStart == null);
    }

    public String[] next() {
        if (!this.onNext) {
            skipToNext();

        }
        this.onNext = false;

        fillStation(this.start, this.line, NetworkFormat.START_INDEX);
        fillStation(this.end, this.line, NetworkFormat.STOP_INDEX);
        double distance = GPS.distance(this.start.latitude, this.start.longitude,
                this.end.latitude, this.end.longitude);
        
        this.line[NetworkFormat.DISTANCE_INDEX] = NumberFormat.getInstance(Locale.ENGLISH)
                .format(distance);
        this.line[NetworkFormat.DURATION_INDEX] = formatTime(
                (long) Math.ceil(distanceToTime(distance,trace.type.max_speed,trace.type.acceleration) * SECONDS_IN_HOURS));
        
        this.line[NetworkFormat.VARIANT_INDEX] = Integer
                .toString(this.lineSegments.get(this.start).size() - 1);
        
        this.line[TRACE_TYPE_INDEX]=trace.getTypeTrace();
        this.line[DEPARTTIME_INDEX]=this.end.getTime().toString();

        return Arrays.copyOf(this.line, this.line.length);
    }

    /** @param stop1
     * @param nextLine
     * @param i */
    private static void fillStation(StopEntry stop, String[] nextLine, int index) {
        nextLine[index] = stop.lname;
        nextLine[index + 1] = MessageFormat.format("{0}, {1}", //$NON-NLS-1$
                GPS_FORMATTER.format(stop.latitude),
                GPS_FORMATTER.format(stop.longitude));

    }


  


    /** @param distanceToTime
     * @param maxspeed
     * @return */
    private static String formatTime(long time) {
        return MessageFormat.format("{0}:{1}", //$NON-NLS-1$
                MINUTES_SECOND_FORMATTER.format(time / SECONDS_IN_MINUTES), MINUTES_SECOND_FORMATTER.format(time % SECONDS_IN_MINUTES));
    }




  

    /** A tool method to give a delay to go through a certain distance.
     * <p>
     * This is a model with an linear acceleration and deceleration periods and a
     * constant speed in between.
     * 
     * The time is calculated by summing the time spent in the acceleration/deceleration phases and the time spent
     * traveling at maximum speed, with an additional fixed dwell time.
     * 
     * @param distance the distance (in km)
     * @param max_speed 
     * @param accelerationMS acceleration M/S**2
     * @return the duration of the trip (in hours) */
    public static double distanceToTime(double distance , int max_speedKMH,double accelerationMS) {
        if(distance<=0 || max_speedKMH<=0 || accelerationMS<=0) return 0;

        // conversion from km/h to m/s

        double speedMS=max_speedKMH*(1000.0/3600.0);


        // calulate acceleration distance  en M
        double distanceAcc=Math.pow(speedMS, 2)/ (2*accelerationMS);


        // calculate time
            
        double timeacce_decc=Math.sqrt( (2*distanceAcc)/ accelerationMS ) /SECONDS_IN_HOURS;

        /* convert to km */
        double TWO_ACCELERATION_DISTANCE =  2*distanceAcc / 1000;


        double time=0;

        if(distance>TWO_ACCELERATION_DISTANCE){
            time=(distance-TWO_ACCELERATION_DISTANCE)/max_speedKMH;
        }
        return time+timeacce_decc+DWELL_TIME;
        

       
        
    }


   



}
