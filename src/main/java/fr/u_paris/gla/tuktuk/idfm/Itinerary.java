package fr.u_paris.gla.tuktuk.idfm;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fr.u_paris.gla.tuktuk.utils.GPS;

public class Itinerary {

    private static class Edge {
        StopEntry destination;
        float weight; // poids de l'arc en km
        int minute; // temps de trajet en minutes
        int second; // temps de trajet en secondes

        Edge(StopEntry destination, float weight, int minute, int second) {
            this.destination = destination;
            this.weight = weight;
            this.minute = minute;
            this.second = second;
        }
    }

    // la liste d'adjacence d'une station
    private Map<StopEntry, List<Edge>> adjencyList = new HashMap<>();

    // fonction temporaire d'ajout de lien entre deux stations en attendant
    // l'extraction des données
    public void addingAdjencyList(StopEntry station, StopEntry adjencyStation, float weight, int minute, int second) {
        if (!adjencyList.containsKey(station)) {
            adjencyList.put(station, new ArrayList<>());
        }
        if (!adjencyList.containsKey(adjencyStation)) {
            adjencyList.put(adjencyStation, new ArrayList<>());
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
        // Vérifier dans la liste des arêtes de 'adjencyStation'
        if (!edgeExist) {
            for (Edge edge : adjencyList.get(adjencyStation)) {
                if (edge.destination.equals(station) && edge.weight == weight && edge.minute == edge.minute
                        && edge.second == edge.second) {
                    edgeExist = true;
                    break;
                }
            }
        }

        // Si l'arête n'existe pas, ajouter les deux directions de l'arête
        if (!edgeExist) {
            adjencyList.get(station).add(new Edge(adjencyStation, weight, minute, second));
            adjencyList.get(adjencyStation).add(new Edge(station, weight, minute, second));
        }
    }

    // fonction cherchant tout les itinéraires possibles entre deux stations
    public List<List<StopEntry>> getAllItinary(StopEntry departure, StopEntry destination) {
        // liste de tous les itinéraires possibles
        List<List<StopEntry>> allItinary = new ArrayList<>();
        // liste de l'itinéraire actuel
        LinkedList<StopEntry> currentItinary = new LinkedList<>();
        // pour éviter de passer par les mêmes stations plusieurs fois
        // Set <StopEntry> visited = new HashSet <> ();
        // fonction de recherche en profondeur pour trouver tout les itinéraires
        // dfs(departure, destination, visited, currentItinary, allItinary);
        return allItinary;
    }

    /**
     * @brief Ajoute une connexion piétonne si le trajet fait moins de 10
     *        minutes
     */
    public void addPedestrianConnectionIfNeeded(StopEntry station1, StopEntry station2) {
        double distance = GPS.distance(station1.latitude, station1.longitude,
                station2.latitude, station2.longitude) * 1000; // en mètres
        double estimatedTime = (distance / 1000) / 5 * 60; // en minutes

        if (estimatedTime <= 10) {
            int minutes = (int) estimatedTime;
            int seconds = (int) ((estimatedTime - minutes) * 60);

            // Ajouter la connexion piétonne
            addingAdjencyList(station1, station2, (float) (distance / 1000), minutes, seconds);
            System.out.println("Ajout d'un trajet piéton entre " + station1.lname + " et " + station2.lname + " ("
                    + minutes + " min)");
        }
    }

    public void parseFile(String file, String station) {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                parseLine(line, station);
            }
        } catch (IOException e) {
            System.out.println("Erreur lors de la lecture du fichier: " + e.getMessage());
        }
    }

    public void parseLine(String line, String station) {
        String[] parts = line.split(";");
        if (parts.length >= 8) {
            String startStation = parts[2].trim().replace("\"", "");
            ;
            String endStation = parts[4].trim().replace("\"", "");
            ;
            String coordinatesStart = parts[3].trim().replace("\"", "");
            ;
            String coordinatesEnd = parts[5].trim().replace("\"", "");
            ;
            String durationString = parts[6].trim().replace("\"", "");
            ;
            String distanceString = parts[7].trim().replace("\"", "");
            ;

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

            if (startStation.equals(station) || endStation.equals(station)) {
                addingAdjencyList(new StopEntry(startStation, longitudeStart, latitudeStart),
                        new StopEntry(endStation, longitudeEnd, latitudeEnd), distance, minute, second);
            }
            // System.out.println("Départ : " + startStation + " --> " + endStation + "
            // Coordonnées départ : " + longitudeStart + " , " + latitudeEnd + " Coordonnées
            // arrivée : " + longitudeEnd + " , " + latitudeEnd + " Durée (s): " +
            // (minute*60+second) + " Distance (km): " + distance);
        } else {
            System.out.println("Format incorrect: " + line);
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

    public static void main(String[] args) {
        Itinerary graph = new Itinerary();
        graph.parseFile("src/main/java/fr/u_paris/gla/tuktuk/idfm/test.txt", "Balard");
        graph.printAdjacencyList();
    }
}
