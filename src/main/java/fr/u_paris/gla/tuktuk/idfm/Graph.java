package main.java.fr.u_paris.gla.tuktuk.idfm;

import java.util.*;

class Graph {
    private Map<StopEntry, List<Edge>> adjList = new HashMap<>();

    public void addEdge(StopEntry from, StopEntry to, double weight) {
        adjList.computeIfAbsent(from, k -> new ArrayList<>()).add(new Edge(to, weight));
        adjList.computeIfAbsent(to, k -> new ArrayList<>()).add(new Edge(from, weight)); // Supposons un graphe non orienté
    }

    public List<StopEntry> dijkstra(StopEntry start, StopEntry end) {
        PriorityQueue<Edge> pq = new PriorityQueue<>(Comparator.comparingDouble(e -> e.weight));
        Map<StopEntry, Double> distances = new HashMap<>();
        Map<StopEntry, StopEntry> previous = new HashMap<>();

        for (StopEntry stop : adjList.keySet()) {
            distances.put(stop, Double.MAX_VALUE);
        }
        distances.put(start, 0.0);
        pq.add(new Edge(start, 0.0));

        while (!pq.isEmpty()) {
            Edge current = pq.poll();
            StopEntry currentStop = current.destination;

            if (currentStop.equals(end)) break; // Arrêt trouvé

            for (Edge neighbor : adjList.getOrDefault(currentStop, Collections.emptyList())) {
                double newDist = distances.get(currentStop) + neighbor.weight;
                if (newDist < distances.get(neighbor.destination)) {
                    distances.put(neighbor.destination, newDist);
                    previous.put(neighbor.destination, currentStop);
                    pq.add(new Edge(neighbor.destination, newDist));
                }
            }
        }

        // Reconstruction du chemin
        List<StopEntry> path = new ArrayList<>();
        for (StopEntry at = end; at != null; at = previous.get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return path;
    }

    private static class Edge {
        StopEntry destination;
        double weight;

        Edge(StopEntry destination, double weight) {
            this.destination = destination;
            this.weight = weight;
        }
    }
}
