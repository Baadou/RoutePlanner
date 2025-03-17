package fr.u_paris.gla.tuktuk.idfm;

import java.util.ArrayList;
import java.util.List;

public final class TraceEntry {
    public final String lname;
    private List<Edge> paths = new ArrayList<>();

    public TraceEntry(String lname) {
        this.lname = lname;
    }

    public List<Edge> getPaths() {
        return new ArrayList<>(paths);
    }

    public void addPath(StopEntry from, StopEntry to, double distance, int minutes, int seconds) {
        paths.add(new Edge(from, to, distance, minutes, seconds));
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder("Ligne: " + lname + "\n");
        for (Edge edge : paths) {
            result.append(edge).append("\n");
        }
        return result.toString();
    }
}
