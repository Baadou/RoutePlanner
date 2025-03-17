package fr.u_paris.gla.tuktuk.idfm;

import java.util.*;
import fr.u_paris.gla.tuktuk.utils.GPS;

public class Graph {
    private Map<StopEntry, List<Edge>> adjList = new HashMap<>();

    public void addEdge(StopEntry from, StopEntry to, double distance, int minutes, int seconds) {
        Edge edge = new Edge(from, to, distance, minutes, seconds);
        adjList.computeIfAbsent(from, k -> new ArrayList<>()).add(edge);
        adjList.computeIfAbsent(to, k -> new ArrayList<>()).add(edge);
    }

    public void addPedestrianEdge(StopEntry from, StopEntry to) {
        double distance = GPS.distance(from.latitude, from.longitude, to.latitude, to.longitude);
        double estimatedTime = (distance / 5) * 60;

        if (estimatedTime <= 10) {
            int minutes = (int) estimatedTime;
            int seconds = (int) ((estimatedTime - minutes) * 60);

            if (!isEdgePresent(from, to)) {
                addEdge(from, to, distance, minutes, seconds);
                System.out.println("Ajout d'un chemin piéton entre " + from.lname + " et " + to.lname);
            }
        }
    }

    private boolean isEdgePresent(StopEntry from, StopEntry to) {
        return adjList.getOrDefault(from, Collections.emptyList())
                .stream().anyMatch(edge -> edge.to.equals(to) || edge.from.equals(to));
    }

    public List<StopEntry> dijkstra(StopEntry start, StopEntry end) {
        PriorityQueue<Edge> pq = new PriorityQueue<>(Comparator.comparingDouble(Edge::getWeight));
        Map<StopEntry, Double> distances = new HashMap<>();
        Map<StopEntry, StopEntry> previous = new HashMap<>();

        for (StopEntry stop : adjList.keySet()) {
            distances.put(stop, Double.MAX_VALUE);
        }
        distances.put(start, 0.0);
        pq.add(new Edge(start, start, 0, 0, 0));

        while (!pq.isEmpty()) {
            Edge current = pq.poll();
            StopEntry currentStop = current.to;

            if (currentStop.equals(end))
                break;

            for (Edge neighbor : adjList.getOrDefault(currentStop, Collections.emptyList())) {
                double newDist = distances.get(currentStop) + neighbor.getWeight();
                if (newDist < distances.get(neighbor.to)) {
                    distances.put(neighbor.to, newDist);
                    previous.put(neighbor.to, currentStop);
                    pq.add(neighbor);
                }
            }
        }

        List<StopEntry> path = new ArrayList<>();
        for (StopEntry at = end; at != null; at = previous.get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return path;
    }
}
