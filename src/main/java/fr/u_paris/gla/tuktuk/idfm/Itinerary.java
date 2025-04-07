package fr.u_paris.gla.tuktuk.idfm;

import java.io.*;
import java.util.*;

import fr.u_paris.gla.tuktuk.utils.GPS;

public class Itinerary {

    private static class Edge {
        StopEntry destination;
        float weight;
        int minute;
        int second;
        String line;

        Edge(StopEntry destination, float weight, int minute, int second, String line) {
            this.destination = destination;
            this.weight = weight;
            this.minute = minute;
            this.second = second;
            this.line = line;
        }
    }

    private Map<StopEntry, List<Edge>> adjencyList = new HashMap<>();
    private Map<String, StopEntry> stations = new HashMap<>();
    private Map<String, List<StopEntry>> spatialIndex = new HashMap<>();

    private String getSpatialKey(double latitude, double longitude, double precisionKm) {
        int latKey = (int) (latitude / (precisionKm / 111.0));
        int lonKey = (int) (longitude / (precisionKm / 85.0));
        return latKey + "," + lonKey;
    }

    public StopEntry getOrCreateStopEntry(String name, double latitude, double longitude) {
        double mergeThresholdKm = 0.1;
        String key = getSpatialKey(latitude, longitude, mergeThresholdKm);

        List<StopEntry> candidates = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                String neighborKey = getSpatialKey(latitude + dy * 0.001, longitude + dx * 0.001, mergeThresholdKm);
                candidates.addAll(spatialIndex.getOrDefault(neighborKey, Collections.emptyList()));
            }
        }

        for (StopEntry existing : candidates) {
            if (GPS.distance(latitude, longitude, existing.latitude, existing.longitude) <= mergeThresholdKm) {
                return existing;
            }
        }

        StopEntry newStop = new StopEntry(name.trim(), latitude, longitude);
        stations.put(String.format("%s@%.5f,%.5f", name.trim(), latitude, longitude), newStop);
        spatialIndex.computeIfAbsent(key, k -> new ArrayList<>()).add(newStop);
        return newStop;
    }

    public void addingAdjencyList(StopEntry station, StopEntry adjencyStation, float weight, int minute, int second,
            String line) {
        if (!adjencyList.containsKey(station)) {
            adjencyList.put(station, new ArrayList<>());
        }
        for (Edge edge : adjencyList.get(station)) {
            if (edge.destination.equals(adjencyStation) && edge.line.equals(line)) {
                return;
            }
        }
        adjencyList.get(station).add(new Edge(adjencyStation, weight, minute, second, line));
    }

    /**
     * Adds pedestrian connections between stations that are close enough to each other
     * @param maxDistanceKm The maximum distance between 2 stations to create a connection
     * @param speedKmH The speed at which the pedestrian walks
     */
    public void addPedestrianConnections(double maxDistanceKm, int speedKmH) {
        for (StopEntry from : stations.values()) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    String neighborKey = getSpatialKey(from.latitude + dy * 0.001, from.longitude + dx * 0.001,
                            maxDistanceKm);
                    for (StopEntry to : spatialIndex.getOrDefault(neighborKey, Collections.emptyList())) {
                        if (!from.equals(to)) {
                            double dist = GPS.distance(from.latitude, from.longitude, to.latitude, to.longitude);
                            if (dist <= maxDistanceKm) {
                                int timeSec = (int) ((dist / speedKmH) * 3600);
                                addingAdjencyList(from, to, (float) dist, timeSec / 60, timeSec % 60, "WALK");
                                addingAdjencyList(to, from, (float) dist, timeSec / 60, timeSec % 60, "WALK");
                            }
                        }
                    }
                }
            }
        }
    }

    public void parseFile(String file, String stationFilter) {
        Map<String, List<String>> linesByLine = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(";");
                if (parts.length >= 9) {
                    String lineName = parts[0].replace("\"", "").trim();
                    linesByLine.computeIfAbsent(lineName, k -> new ArrayList<>()).add(line);
                }
            }
        } catch (IOException e) {
            System.out.println("Erreur lecture fichier: " + e.getMessage());
        }

        for (List<String> lignes : linesByLine.values()) {
            for (String l : lignes) {
                parseLine(l, stationFilter);
            }
        }

        addPedestrianConnections(0.5, 5);
    }


    public void parseLine(String line, String stationFilter) {
        try {
            line = line.replace("\"", "").trim();
            String[] parts = line.split(";");
            if (parts.length >= 9) {
                String lineNumber = parts[0].trim();
                String startStation = parts[2].trim();
                String endStation = parts[4].trim();
                String[] coordStart = parts[3].split(",");
                String[] coordEnd = parts[5].split(",");
                double latStart = Double.parseDouble(coordStart[0].trim());
                double lonStart = Double.parseDouble(coordStart[1].trim());
                double latEnd = Double.parseDouble(coordEnd[0].trim());
                double lonEnd = Double.parseDouble(coordEnd[1].trim());

                String[] dur = parts[6].trim().split(":");
                int min = Integer.parseInt(dur[0]);
                int sec = Integer.parseInt(dur[1]);

                float dist = Float.parseFloat(parts[8].trim());

                StopEntry from = getOrCreateStopEntry(startStation, latStart, lonStart);
                StopEntry to = getOrCreateStopEntry(endStation, latEnd, lonEnd);

                if (stationFilter.isEmpty() || startStation.equalsIgnoreCase(stationFilter)
                        || endStation.equalsIgnoreCase(stationFilter)) {
                    addingAdjencyList(from, to, dist, min, sec, lineNumber);
                }
            }
        } catch (Exception e) {
            System.out.println("Erreur parseLine: " + line + " => " + e.getMessage());
        }
    }

    public StopEntry getStopEntry(String lname) {
        for (StopEntry s : stations.values()) {
            if (s.lname.equalsIgnoreCase(lname)) {
                return s;
            }
        }
        return null;
    }

    public List<StopEntry> getAllStops() {
        return new ArrayList<>(stations.values());
    }

    public void printAdjacencyList() {
        System.out.println("Liste d'adjacence: ");
        for (Map.Entry<StopEntry, List<Edge>> list : adjencyList.entrySet()) {
            // System.out.print("Station: " + list.getKey().lname + " [" +
            // list.getKey().longitude + ", " + list.getKey().latitude + "]");
            System.out.println("Station: " + list.getKey().lname);
            for (Edge edge : list.getValue()) {
                // System.out.println(" --> " + edge.destination.lname + " [" +
                // edge.destination.longitude + ", "+ edge.destination.latitude +"]" + ", Poids:
                // " + edge.weight + ", Temps: " + String.format("%d:%02d", edge.minute,
                // edge.second));
                System.out.println(" --> " + edge.destination.lname + ", Poids: " + edge.weight + ", Temps: "
                        + String.format("%d:%02d", edge.minute, edge.second));
            }
            System.out.println("-------------------------------------------------------------");
        }
    }

    /**
     * Finds the shortest path between 2 stations
     * @param source Starting point
     * @param destination Ending point
     * @return
     */
    public List<StopEntry> dijkstraShortestPath(StopEntry source, StopEntry destination) {
        // distances (en secondes ici)
        Map<StopEntry, Integer> times = new HashMap<>();
        Map<StopEntry, StopEntry> previous = new HashMap<>();
        Map<StopEntry, String> previousLine = new HashMap<>();

        for (StopEntry station : adjencyList.keySet()) {
            times.put(station, Integer.MAX_VALUE);
            previous.put(station, null);
            previousLine.put(station, null);
        }
        times.put(source, 0);

        PriorityQueue<StopEntry> queue = new PriorityQueue<>(Comparator.comparing(times::get));
        queue.add(source);

        while (!queue.isEmpty()) {
            StopEntry current = queue.poll();

            if (current.equals(destination))
                break;

            List<Edge> edges = adjencyList.get(current);
            if (edges != null) {
                for (Edge edge : edges) {
                    StopEntry neighbor = edge.destination;
                    if (!times.containsKey(neighbor))
                        continue;

                    int currentTime = times.get(current);
                    int travelTime = edge.minute * 60 + edge.second;

                    int penalty = 0;
                    String currentUsedLine = previousLine.get(current);
                    if (currentUsedLine != null && !currentUsedLine.equals(edge.line)) {
                        penalty = 300; // 5 minutes de pénalité
                    }

                    int alt = currentTime + travelTime + penalty;
                    if (alt < times.get(neighbor)) {
                        times.put(neighbor, alt);
                        previous.put(neighbor, current);
                        previousLine.put(neighbor, edge.line);
                        queue.remove(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }

        // Reconstruction du chemin
        LinkedList<StopEntry> path = new LinkedList<>();
        StopEntry step = destination;
        if (previous.get(step) == null && !step.equals(source))
            return null;

        while (step != null) {
            path.addFirst(step);
            step = previous.get(step);
        }
        return path;
    }

    /**
     * Prints an itinerary in the terminal
     * @param departure Starting point of the itenerary
     * @param destination Ending point
     */
    public void printItinerary(StopEntry departure, StopEntry destination) {
        for (StopEntry stop : stations.values()) {
            if (stop.lname.trim().equalsIgnoreCase(departure.lname)) {
                double d = GPS.distance(stop.latitude, stop.longitude, departure.latitude, departure.longitude);
                if (d < 0.05) { // 50 mètres de tolérance
                    departure = stop;
                }
            }

            if (stop.lname.trim().equalsIgnoreCase(destination.lname)) {
                double d = GPS.distance(stop.latitude, stop.longitude, destination.latitude, destination.longitude);
                if (d < 0.05) {
                    destination = stop;
                }
            }
        }

        if (departure == null || destination == null) {
            System.out.println("Les stations de départ ou d'arrivée n'ont pas été trouvées dans le fichier.");
            return;
        }

        List<StopEntry> shortestPath = dijkstraShortestPath(departure, destination);
        if (shortestPath == null || shortestPath.isEmpty()) {
            System.out.println("Aucun chemin trouvé entre " + departure.lname + " et " + destination.lname);
            return;
        }

        System.out.println("\nChemin le plus court de " + departure.lname + " à " + destination.lname + " :");
        float totalDistance = 0.0f;
        int totalTimeSeconds = 0;

        for (int i = 0; i < shortestPath.size() - 1; i++) {
            StopEntry current = shortestPath.get(i);
            StopEntry next = shortestPath.get(i + 1);
            List<Edge> edges = adjencyList.get(current);
            boolean found = false;

            if (edges != null) {
                for (Edge edge : edges) {
                    if (edge.destination.equals(next)) {
                        System.out.printf("  Ligne %s : %s -> %s\n",
                                edge.line,
                                current.lname,
                                next.lname);
                        System.out.printf("    |> Distance : %.2f km, Durée : %02d:%02d\n",
                                edge.weight,
                                edge.minute,
                                edge.second);
                        totalDistance += edge.weight;
                        totalTimeSeconds += edge.minute * 60 + edge.second;
                        found = true;
                        break;
                    }
                }
            }

            if (!found) {
                System.out.println("Erreur : pas d'arête trouvée entre " + current.lname + " et " + next.lname);
            }
        }

        int totalMinutes = totalTimeSeconds / 60;
        int remainingSeconds = totalTimeSeconds % 60;
        System.out.printf("\nDistance totale : %.2f km\n", totalDistance);
        System.out.println("Temps total : " + totalMinutes + " minutes " + remainingSeconds + " secondes");
    }


    public int calculateTotalTravelTime(List<StopEntry> shortestPath) {
        int totalTimeSeconds = 0;
    
        for (int i = 0; i < shortestPath.size() - 1; i++) {
            StopEntry current = shortestPath.get(i);
            StopEntry next = shortestPath.get(i + 1);
            List<Edge> edges = adjencyList.get(current);
    
            if (edges != null) {
                for (Edge edge : edges) {
                    if (edge.destination.equals(next)) {
                        totalTimeSeconds += edge.minute * 60 + edge.second;
                        break;
                    }
                }
            }
        }
    
        return totalTimeSeconds;
    }
}
