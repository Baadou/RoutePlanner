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
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import fr.u_paris.gla.tuktuk.io.NetworkFormat;

public final class CSVStreamProvider {
    private static final NumberFormat GPS_FORMATTER = NetworkFormat
            .getGPSFormatter();
    private static final NumberFormat MINUTES_SECOND_FORMATTER = NumberFormat
            .getInstance(Locale.ENGLISH);
    static {
        MINUTES_SECOND_FORMATTER.setMinimumIntegerDigits(2);
    }

    // Magically chosen values
    /** Maximal speed in km/h */
    private static final double MAX_SPEED = 5;
    /** Distance to reach maximal speed in km */
    private static final double TWO_ACCELERATION_DISTANCE = 0.2;

    private String[] line = new String[NetworkFormat.NUMBER_COLUMNS];

    private Iterator<TraceEntry> currentTrace;
    private Iterator<Edge> currentPath = Collections.emptyIterator();
    Map<StopEntry, Set<StopEntry>> lineSegments = new HashMap<>();

    private Edge currentEdge;

    private boolean hasNext = false;
    private boolean onNext = false;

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
            if (!this.currentPath.hasNext()) {
                skipToNextCandidatePath();
            }
            if (this.onNext) {
                return;
            }
            skipToNextNewSegment();
        }
    }

    private void skipToNextNewSegment() {
        this.lineSegments.putIfAbsent(this.currentEdge.from, new HashSet<>());

        do {
            this.currentEdge = this.currentPath.next();
        } while (this.lineSegments.get(this.currentEdge.from).contains(this.currentEdge.to)
                && this.currentPath.hasNext());

        if (!this.lineSegments.get(this.currentEdge.from).contains(this.currentEdge.to)) {
            this.lineSegments.get(this.currentEdge.from).add(this.currentEdge.to);
            this.onNext = true;
            this.hasNext = true;
        }
    }

    /**
     * Move the reading head of path to the next one that has at least two
     * elements
     */
    private void skipToNextCandidatePath() {
        do {
            while (!this.currentPath.hasNext()) {
                if (!this.currentTrace.hasNext()) {
                    this.hasNext = false;
                    this.onNext = true;
                    return;
                }
                TraceEntry trace = this.currentTrace.next();

                if (trace.getPaths().isEmpty()) {
                    continue; // Skip empty traces
                }

                this.currentPath = trace.getPaths().iterator();
                this.line[NetworkFormat.LINE_INDEX] = trace.lname;
                this.lineSegments.clear();
            }
        } while (!this.currentPath.hasNext());
    }

    public String[] next() {
        if (!this.onNext) {
            skipToNext();
        }
        this.onNext = false;

        fillStation(this.currentEdge.from, this.line, NetworkFormat.START_INDEX);
        fillStation(this.currentEdge.to, this.line, NetworkFormat.STOP_INDEX);
        this.line[NetworkFormat.DISTANCE_INDEX] = String.format(Locale.ENGLISH, "%.3f", this.currentEdge.distance);
        this.line[NetworkFormat.DURATION_INDEX] = formatTime(this.currentEdge.minutes, this.currentEdge.seconds);
        this.line[NetworkFormat.VARIANT_INDEX] = Integer
                .toString(this.lineSegments.get(this.currentEdge.from).size() - 1);

        return Arrays.copyOf(this.line, this.line.length);
    }

    /**
     * @param stop1
     * @param nextLine
     * @param i
     */
    private static void fillStation(StopEntry stop, String[] nextLine, int index) {
        nextLine[index] = stop.lname;
        nextLine[index + 1] = MessageFormat.format("{0}, {1}",
                GPS_FORMATTER.format(stop.latitude),
                GPS_FORMATTER.format(stop.longitude));
    }

    private static String formatTime(int minutes, int seconds) {
        return MessageFormat.format("{0}:{1}", //$NON-NLS-1$
                MINUTES_SECOND_FORMATTER.format(minutes),
                MINUTES_SECOND_FORMATTER.format(seconds));
    }

    /**
     * A tool method to give a delay to go through a certain distance.
     * <p>
     * This is a model with an linear acceleration and deceleration periods and a
     * constant speed in between.
     * 
     * @param distance the distance (in km)
     * @return the duration of the trip (in hours)
     */
    private static double distanceToTime(double distance) {
        return Math.max(0, distance - TWO_ACCELERATION_DISTANCE) / MAX_SPEED
                + Math.pow(Math.min(distance, TWO_ACCELERATION_DISTANCE) / MAX_SPEED, 2);
    }

}
