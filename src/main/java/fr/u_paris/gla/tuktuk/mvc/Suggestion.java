package fr.u_paris.gla.tuktuk.mvc;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public class Suggestion {
    public enum Type { STATION, ADDRESS }

    public final Type type;
    public final StopEntry stop;
    public final String label;
    public final String nameLine;
    public final String  transportType;

    public Suggestion(Type type, StopEntry stop, String label, String nameLine, String transportType) {
        this.type = type;
        this.stop = stop;
        this.label = label;
        this.nameLine = nameLine;
        this.transportType = transportType;
    }
}