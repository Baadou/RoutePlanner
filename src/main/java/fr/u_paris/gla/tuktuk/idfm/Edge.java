package fr.u_paris.gla.tuktuk.idfm;

/** Représente une connexion entre deux stations (transport ou marche) */
public class Edge {
    public StopEntry from;
    public StopEntry to;
    public final double distance; // En km
    public final int minutes;
    public final int seconds;

    /** Constructeur principal */
    public Edge(StopEntry from, StopEntry to, double distance, int minutes, int seconds) {
        this.from = from;
        this.to = to;
        this.distance = distance;
        this.minutes = minutes;
        this.seconds = seconds;
    }

    /** Poids en fonction du temps (pour Dijkstra) */
    public double getWeight() {
        return minutes + (seconds / 60.0);
    }

    @Override
    public String toString() {
        return from.lname + " → " + to.lname + " (" + distance + " km, " + minutes + ":"
                + String.format("%02d", seconds) + " min)";
    }
}
