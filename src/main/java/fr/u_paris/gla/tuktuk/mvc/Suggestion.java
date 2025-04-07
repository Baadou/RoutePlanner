package fr.u_paris.gla.tuktuk.mvc;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public class Suggestion {
    public enum Type { STATION, ADDRESS }

    public final Type type;
    public final StopEntry stop;
    public final String label;

    public Suggestion(Type type, StopEntry stop, String label) {
        this.type = type;
        this.stop = stop;
        this.label = label;
    }
}
