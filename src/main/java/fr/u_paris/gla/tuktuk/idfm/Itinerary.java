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
            this.line=line;
        }
    }
    // la liste d'adjacence d'une station
    private Map <StopEntry, List<Edge>> adjencyList = new HashMap <> (); 

    //map pour stocker les stations déjà créées.
    private Map<String, StopEntry> stations = new HashMap<>();

    private StopEntry getOrCreateStopEntry(String name, double longitude, double latitude) {
        String key = name.trim();
        if (!stations.containsKey(key)) {
            stations.put(key, new StopEntry(key, longitude, latitude));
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
            if (edge.destination.equals(adjencyStation) && edge.weight == weight && edge.minute == edge.minute && edge.second == edge.second) {
                edgeExist = true;
                break;
            }
        }
        // Si l'arête n'existe pas, ajouter les deux directions de l'arête
        if (!edgeExist) {
            adjencyList.get(station).add(new Edge(adjencyStation, weight, minute, second,line));
        }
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
    
        // on construit d'une carte des connexions : pour chaque station de départ, l'ensemble des destinations atteintes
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
    
        // traitement de chaque ligne et vérification de l'existence de la connexion inverse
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
    
                // on vérifie que la connexion inverse existe : destination -> departure
                if (!connections.containsKey(destination) || !connections.get(destination).contains(departure)) {
                    errorWriter.write(line);
                    errorWriter.newLine();
                    continue; // on ignore la ligne problématique pour le traitement du graphe
                }
    
                // Si tout est OK, on traite la ligne normalement
                try {
                    parseLine(line, stationFilter);
                } catch (Exception e) {
                    errorWriter.write(line);
                    errorWriter.newLine();
                }
            }
        } catch (IOException e) {
            System.out.println("Erreur lors de l'écriture du fichier d'erreurs: " + e.getMessage());
        }
    }
    

    public void parseLine(String line, String station) {
        String[] parts = line.split(";");
        if (parts.length >= 8) {
            String lineNumber = parts[0].trim().replace("\"", "");;
            String startStation = parts[2].trim().replace("\"", "");;
            String endStation = parts[4].trim().replace("\"", "");;
            String coordinatesStart = parts[3].trim().replace("\"", "");;
            String coordinatesEnd = parts[5].trim().replace("\"", "");;
            String durationString = parts[6].trim().replace("\"", "");;
            String distanceString = parts[7].trim().replace("\"", "");;  

            Float distance = Float.parseFloat(distanceString);

            String[] partsCoodStart = coordinatesStart.split(",");
            String[] partsCoorEnd = coordinatesEnd.split(",");
            Double longitudeStart = Double.parseDouble(partsCoodStart[0]);
            Double latitudeStart = Double.parseDouble(partsCoodStart[1]);
            Double longitudeEnd = Double.parseDouble(partsCoorEnd[0]);
            Double latitudeEnd = Double.parseDouble(partsCoorEnd[1]);

            String[] partsSecond = durationString.split(":");
            int minute = Integer.parseInt(partsSecond[0]);
            int second = Integer.parseInt(partsSecond[1]);

            StopEntry startEntry = getOrCreateStopEntry(startStation, longitudeStart, latitudeStart);
            StopEntry endEntry = getOrCreateStopEntry(endStation, longitudeEnd, latitudeEnd);
            if (station.isEmpty() || startStation.equals(station) || endStation.equals(station)) {
                addingAdjencyList(startEntry, endEntry, distance, minute, second,lineNumber);
            }

            //System.out.println("Départ : " + startStation + " --> " + endStation + " Coordonnées départ : " + longitudeStart + " , " + latitudeEnd + " Coordonnées arrivée : " + longitudeEnd + " , " + latitudeEnd + " Durée (s): " + (minute*60+second) + " Distance (km): " + distance);
        } else {
            System.out.println("Format incorrect: " + line);
        }
    }

    public void printAdjacencyList() {
        System.out.println("Liste d'adjacence: ");
        for (Map.Entry<StopEntry, List<Edge>> list : adjencyList.entrySet()) {
            //System.out.print("Station: " + list.getKey().lname + " [" + list.getKey().longitude + ", " + list.getKey().latitude + "]");
            System.out.println("Station: " + list.getKey().lname);
            for (Edge edge : list.getValue()) {
                //System.out.println(" --> " + edge.destination.lname + " [" + edge.destination.longitude + ", "+ edge.destination.latitude +"]" + ", Poids: " + edge.weight + ", Temps: " + String.format("%d:%02d", edge.minute, edge.second));
                System.out.println(" --> " + edge.destination.lname + ", Poids: " + edge.weight + ", Temps: " + String.format("%d:%02d", edge.minute, edge.second));
            }
            System.out.println("-------------------------------------------------------------");
        }
    }


    public List<StopEntry> dijkstraShortestPath(StopEntry source, StopEntry destination) {
        // maps pour stocker la distance minimale depuis la source et le prédécesseur de chaque station
        Map<StopEntry, Float> distances = new HashMap<>();
        Map<StopEntry, StopEntry> previous = new HashMap<>();

        // initialisation : on considère la distance de chaque station comme infinie
        for (StopEntry station : adjencyList.keySet()) {
            distances.put(station, Float.MAX_VALUE);
            previous.put(station, null);
        }
        distances.put(source, 0f);

        // on utilise une file de priorité pour traiter la station avec la plus petite distance actuelle
        PriorityQueue<StopEntry> queue = new PriorityQueue<>(Comparator.comparing(distances::get));
        queue.add(source);

        while (!queue.isEmpty()) {
        StopEntry current = queue.poll();
        // Si on a atteint la destination, on peut interrompre la recherche
        if (current.equals(destination)) {
            break;
        }
        List<Edge> edges = adjencyList.get(current);
        if (edges != null) {
            for (Edge edge : edges) {
                StopEntry neighbor = edge.destination;
                // Vérifier que la station a été initialisée
                if (!distances.containsKey(neighbor)) {
                    System.err.println("Station non initialisée dans distances: " + neighbor.lname);
                    continue; // On ignore cette arête problématique
                }
                float alt = distances.get(current) + edge.weight; // ou pour le temps : edge.minute * 60 + edge.second
                if (alt < distances.get(neighbor)) {
                    distances.put(neighbor, alt);
                    previous.put(neighbor, current);
                    queue.remove(neighbor);
                    queue.add(neighbor);
                }
            }
            
        }
    }


        // reconstruction du chemin en partant de la destination
        LinkedList<StopEntry> path = new LinkedList<>();
        StopEntry step = destination;
        if (previous.get(step) == null && !step.equals(source)) {
            // Aucun chemin trouvé
            return null;
        }
        while (step != null) {
            path.addFirst(step);
            step = previous.get(step);
        }
        return path;
    }


    public void printItinerary(String departureName, String destinationName) {
        // recherche des StopEntry correspondant aux noms de départ et d'arrivée
        StopEntry departure = null;
        StopEntry destination = null;
        for (StopEntry stop : adjencyList.keySet()) {
            if (stop.lname.trim().equals(departureName)) {
                departure = stop;
            }
            if (stop.lname.trim().equals(destinationName)) {
                destination = stop;
            }
        }
        if (departure == null || destination == null) {
            System.out.println("Les stations de départ ou d'arrivée n'ont pas été trouvées dans le fichier.");
            return;
        }
        
        // Calcul du plus court chemin avec Dijkstra
        List<StopEntry> shortestPath = dijkstraShortestPath(departure, destination);
        if (shortestPath == null || shortestPath.isEmpty()) {
            System.out.println("Aucun chemin trouvé entre " + departureName + " et " + destinationName);
            return;
        }
        
        System.out.println("Chemin le plus court de " + departure.lname + " à " + destination.lname + " :");
        float totalDistance = 0.0f;
        int totalTimeSeconds = 0;
        System.out.println(departure.lname);
        // parcours du chemin pour afficher chaque segment
        for (int i = 0; i < shortestPath.size() - 1; i++) {
            StopEntry current = shortestPath.get(i);
            StopEntry next = shortestPath.get(i + 1);
            List<Edge> edges = adjencyList.get(current);
            boolean found = false;
            if (edges != null) {
                for (Edge edge : edges) {
                    if (edge.destination.equals(next)) {
                        System.out.println("Ligne " + edge.line + " : " + next.lname );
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
        System.out.println("Distance totale : " + totalDistance + " km");
        System.out.println("Temps total : " + totalMinutes + " minutes " + remainingSeconds + " secondes");
    }
    
    
    public static void main(String[] args) {
        Itinerary graph = new Itinerary();
    
        graph.parseFile("src/main/java/fr/u_paris/gla/tuktuk/idfm/test.txt", "");
        //graph.printAdjacencyList();
    
        graph.printItinerary("Claude Bernard", "Kennedy");
    }
}
