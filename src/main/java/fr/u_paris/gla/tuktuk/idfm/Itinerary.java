package fr.u_paris.gla.tuktuk.idfm;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fr.u_paris.gla.tuktuk.utils.GPS;

import java.util.PriorityQueue;
import java.util.Comparator;

public class Itinerary {

    private static class Edge {
        StopEntry destination;
        float weight; // poids de l'arc en km
        int minute; // temps de trajet en minutes
        int second; // temps de trajet en secondes
        String line;// Nom de la ligne

        Edge(StopEntry destination, float weight, int minute, int second, String line) {
            this.destination = destination;
            this.weight = weight;
            this.minute = minute;
            this.second = second;
            this.line = line;
        }
    }

    // la liste d'adjacence d'une station
    private Map<StopEntry, List<Edge>> adjencyList = new HashMap<>();

    // map pour stocker les stations déjà créées.
    private Map<String, StopEntry> stations = new HashMap<>();

    public StopEntry getOrCreateStopEntry(String name, double longitude, double latitude) {
        String key = String.format("%s@%.5f,%.5f", name.trim(), latitude, longitude);
        if (!stations.containsKey(key)) {
            stations.put(key, new StopEntry(name.trim(), latitude, longitude));
        }
        return stations.get(key);
    }


    public StopEntry getStopEntry(String name) {
        return stations.get(name);
    }

    public Set<String> getStations() {
        return Collections.unmodifiableSet(stations.keySet());
    }



    // fonction temporaire d'ajout de lien entre deux stations en attendant l'extraction des données
    public void addingAdjencyList (StopEntry station, StopEntry adjencyStation, float weight, int minute, int second, String line) {
        if(!adjencyList.containsKey(station)) { 
            adjencyList.put(station, new ArrayList <> ());
        }
        // vérifie si les côtés adjacents existent déjà
        boolean edgeExist = false;
        for (Edge edge : adjencyList.get(station)) {
            if (edge.destination.equals(adjencyStation) && edge.weight == weight && edge.minute == edge.minute
                    && edge.second == edge.second) {
                edgeExist = true;
                break;
            }
        }
        // Si l'arête n'existe pas, ajouter les deux directions de l'arête
        if (!edgeExist) {
            adjencyList.get(station).add(new Edge(adjencyStation, weight, minute, second, line));
        }
    }

    public void addPedestrianConnections(List<StopEntry> stops, double maxWalkingDistanceKm, int walkingSpeedKmH) {
        for (int i = 0; i < stops.size(); i++) {
            StopEntry from = stops.get(i);
            for (int j = i + 1; j < stops.size(); j++) {
                StopEntry to = stops.get(j);
                double distance = GPS.distance(from.latitude, from.longitude, to.latitude, to.longitude);
                if (distance <= maxWalkingDistanceKm) {
                    int timeInSeconds = (int) Math.round((distance / walkingSpeedKmH) * 3600);
                    int minutes = timeInSeconds / 60;
                    int seconds = timeInSeconds % 60;

                    Edge edge1 = new Edge(to, (float) distance, minutes, seconds, "WALK");
                    Edge edge2 = new Edge(from, (float) distance, minutes, seconds, "WALK");

                    adjencyList.computeIfAbsent(from, k -> new ArrayList<>());
                    adjencyList.computeIfAbsent(to, k -> new ArrayList<>());

                    adjencyList.get(from).add(edge1);
                    adjencyList.get(to).add(edge2);
                }
            }
        }
    }

    public void mergeNearbyStations(double thresholdKm) {
        List<StopEntry> allStops = new ArrayList<>(stations.values());
        Map<StopEntry, StopEntry> representativeMap = new HashMap<>();

        System.out.println("\n[DEBUG] Début du mergeNearbyStations avec threshold = " + thresholdKm);
        System.out.println("[DEBUG] Nombre initial de stations : " + allStops.size());

        // Étape 1 : groupement
        for (int i = 0; i < allStops.size(); i++) {
            StopEntry a = allStops.get(i);
            if (representativeMap.containsKey(a))
                continue;

            representativeMap.put(a, a); // a devient représentant de son groupe
            for (int j = i + 1; j < allStops.size(); j++) {
                StopEntry b = allStops.get(j);
                double dist = GPS.distance(a.latitude, a.longitude, b.latitude, b.longitude);
                if (dist <= thresholdKm) {
                    representativeMap.put(b, a);
                    // System.out.printf("[MERGE] %s fusionné avec %s (%.3f km)\n", b.lname,
                    // a.lname, dist);
                }
            }
        }

        System.out.println(
                "[DEBUG] Nombre de représentants uniques : " + representativeMap.values().stream().distinct().count());

        // Étape 2 : reconstruire l'adjacence
        Map<StopEntry, List<Edge>> newAdjList = new HashMap<>();

        for (Map.Entry<StopEntry, List<Edge>> entry : adjencyList.entrySet()) {
            StopEntry newFrom = representativeMap.getOrDefault(entry.getKey(), entry.getKey());
            newAdjList.putIfAbsent(newFrom, new ArrayList<>());

            for (Edge edge : entry.getValue()) {
                StopEntry newTo = representativeMap.getOrDefault(edge.destination, edge.destination);

                if (!newFrom.equals(newTo)) {
                    boolean exists = newAdjList.get(newFrom).stream()
                            .anyMatch(e -> e.destination.equals(newTo) && e.line.equals(edge.line));
                    if (!exists) {
                        newAdjList.get(newFrom).add(new Edge(newTo, edge.weight, edge.minute, edge.second, edge.line));
                        // System.out.printf("[EDGE] Ajout de %s -> %s (%.2f km)\n",
                        // newFrom.lname, newTo.lname, edge.weight);
                    }
                }
            }
        }

        // Étape 3 : mise à jour des maps
        adjencyList = newAdjList;
        stations = new HashMap<>();

        for (StopEntry s : representativeMap.keySet()) {
            StopEntry rep = representativeMap.get(s);
            String key = String.format("%s@%.5f,%.5f", rep.lname.trim(), rep.latitude, rep.longitude);
            stations.putIfAbsent(key, rep);
        }

        System.out.println("[DEBUG] Nombre final de stations après merge : " + stations.size());
        System.out.println("[DEBUG] Fin de mergeNearbyStations\n");
    }

    public List<StopEntry> getAllStops() {
        // System.out.println(stations.values().size());
        return new ArrayList<>(stations.values());
    }

    public void parseFile(String file, String stationFilter) {
        List<String> lines = new ArrayList<>();

        // lecture de toutes les lignes du CSV
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            System.out.println("Erreur lors de la lecture du fichier: " + e.getMessage());
            return;
        }

        // on construit d'une carte des connexions : pour chaque station de départ,
        // l'ensemble des destinations atteintes
        Map<String, Set<String>> connections = new HashMap<>();
        for (String line : lines) {
            String[] parts = line.split(";");
            if (parts.length >= 8) {
                // normalisation des noms en minuscules et suppression des espaces superflus
                String departure = parts[2].trim().replace("\"", "").toLowerCase();
                String destination = parts[4].trim().replace("\"", "").toLowerCase();
                connections.computeIfAbsent(departure, k -> new HashSet<>()).add(destination);
            }
        }

        // traitement de chaque ligne et vérification de l'existence de la connexion
        // inverse
        try (BufferedWriter errorWriter = new BufferedWriter(new FileWriter("errors.txt"))) {
            for (String line : lines) {
                String[] parts = line.split(";");
                if (parts.length < 8) {
                    // Format incorrect
                    errorWriter.write(line);
                    errorWriter.newLine();
                    continue;
                }
                String departure = parts[2].trim().replace("\"", "").toLowerCase();
                String destination = parts[4].trim().replace("\"", "").toLowerCase();

                // // on vérifie que la connexion inverse existe : destination -> departure
                // if (!connections.containsKey(destination) ||
                // !connections.get(destination).contains(departure)) {
                // errorWriter.write(line);
                // errorWriter.newLine();
                // continue; // on ignore la ligne problématique pour le traitement du graphe
                // }

                // Si tout est OK, on traite la ligne normalement
                try {
                    parseLine(line, stationFilter);
                } catch (Exception e) {
                    errorWriter.write(line);
                    errorWriter.newLine();
                }
            }
            // On fusionne les stations proches
            mergeNearbyStations(0.05);
            // Ajout des connexions piétonnes
            addPedestrianConnections(new ArrayList<>(stations.values()), 0.3, 5);

        } catch (IOException e) {
            System.out.println("Erreur lors de l'écriture du fichier d'erreurs: " + e.getMessage());
        }
    }

    public void parseLine(String line, String station) {
        try {
            line = line.replace("\"", "").trim();
            String[] parts = line.split(";");
            if (parts.length >= 9) {
                String lineNumber = parts[0].trim();
                String startStation = parts[2].trim();
                String endStation = parts[4].trim();
                String coordinatesStart = parts[3].trim();
                String coordinatesEnd = parts[5].trim();
                String durationString = parts[6].trim();
                String transportType = parts[7].trim();
                String distanceString = parts[8].trim();

                // Distance
                Float distance = Float.parseFloat(distanceString);

                // Coordonnées
                String[] partsCoodStart = coordinatesStart.split(",");
                String[] partsCoorEnd = coordinatesEnd.split(",");
                Double longitudeStart = Double.parseDouble(partsCoodStart[1].trim());
                Double latitudeStart = Double.parseDouble(partsCoodStart[0].trim());
                Double longitudeEnd = Double.parseDouble(partsCoorEnd[1].trim());
                Double latitudeEnd = Double.parseDouble(partsCoorEnd[0].trim());

                // Durée (format mm:ss)
                String[] partsSecond = durationString.split(":");
                int minute = Integer.parseInt(partsSecond[0].trim());
                int second = Integer.parseInt(partsSecond[1].trim());

                // Création ou récupération des arrêts
                StopEntry startEntry = getOrCreateStopEntry(startStation, latitudeStart, longitudeStart);
                StopEntry endEntry = getOrCreateStopEntry(endStation, latitudeEnd, longitudeEnd);

                // Ajout si non filtré
                if (station.isEmpty() || startStation.equalsIgnoreCase(station)
                        || endStation.equalsIgnoreCase(station)) {
                    addingAdjencyList(startEntry, endEntry, distance, minute, second, lineNumber);
                }

            } else {
                System.out.println("Format incorrect (colonnes < 9) : " + line);
            }
        } catch (Exception e) {
            System.out.println("Erreur lors de l'analyse de la ligne : " + line);
            System.out.println("Exception : " + e.getMessage());
        }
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

    public void printItinerary(String departureName, String destinationName) {
        StopEntry departure = null;
        StopEntry destination = null;

        for (StopEntry stop : stations.values()) {
            if (stop.lname.trim().equalsIgnoreCase(departureName)) {
                departure = stop;
            }
            if (stop.lname.trim().equalsIgnoreCase(destinationName)) {
                destination = stop;
            }
        }

        if (departure == null || destination == null) {
            System.out.println("Les stations de départ ou d'arrivée n'ont pas été trouvées dans le fichier.");
            return;
        }

        List<StopEntry> shortestPath = dijkstraShortestPath(departure, destination);
        if (shortestPath == null || shortestPath.isEmpty()) {
            System.out.println("Aucun chemin trouvé entre " + departureName + " et " + destinationName);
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

    public static void main(String[] args) {
        Itinerary graph = new Itinerary();

        graph.parseFile("src/main/java/fr/u_paris/gla/tuktuk/idfm/test.txt", "");
        // graph.printAdjacencyList();

        graph.printItinerary("Claude Bernard", "Kennedy");
    }
}
