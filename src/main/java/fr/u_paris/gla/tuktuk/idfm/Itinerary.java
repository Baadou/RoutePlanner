package fr.u_paris.gla.tuktuk.idfm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Itinerary {

    // la liste d'adjacence d'une station
    private Map <String, List<String>> adjencyList = new HashMap <> (); 

    // fonction temporaire d'ajout de lien entre deux stations en attendant l'extraction des données
    public void addingAdjencyList (String station, String adjencyStation) {
        if(!adjencyList.containsKey(station)) { 
            adjencyList.put(station, new ArrayList <> ());
        }
        if(!adjencyList.containsKey(adjencyStation)) {
            adjencyList.put(adjencyStation, new ArrayList <> ());
        }
        adjencyList.get(station).add(adjencyStation);
        adjencyList.get(adjencyStation).add(station);
    }

    // fonction cherchant tout les itinéraires possibles entre deux stations
    public List<List<String>> getAllItinary (String departure, String destination){
        // liste de tous les itinéraires possibles
        List <List<String>> allItinary = new ArrayList<>();
        // liste de l'itinéraire actuel
        LinkedList <String> currentItinary = new LinkedList<>();
        // pour éviter de passer par les mêmes stations plusieurs fois
        Set <String> visited = new HashSet <> ();
        // fonction de recherche en profondeur pour trouver tout les itinéraires
        dfs(departure, destination, visited, currentItinary, allItinary);
        return allItinary;
    }

    // fonction de recherche en profondeur (DFS) pour trouver tout les itinéraires possibles
    public void dfs (String current, String destination, Set <String> visited, LinkedList <String> currentItinary, List <List<String>> allItinary) {
        currentItinary.add(current);
        visited.add(current);
        if(current.equals(destination)) {
            allItinary.add(new ArrayList <> (currentItinary));
        } else {
            for(String adjencyStation : adjencyList.get(current)) {
                if(!visited.contains(adjencyStation)) {
                    dfs(adjencyStation, destination, visited, currentItinary, allItinary);
                }
            }
        }
        // backtracking
        currentItinary.removeLast();
        visited.remove(current);
    }

    // test
    public static void main(String[] args) {
        Itinerary graph = new Itinerary();
        graph.addingAdjencyList("A", "B"); //A -> B
        graph.addingAdjencyList("B", "J"); //B -> J
        graph.addingAdjencyList("B", "E"); //B -> E
        graph.addingAdjencyList("B", "C"); //B -> C
        graph.addingAdjencyList("C", "J"); //C -> J
        graph.addingAdjencyList("E", "D"); //E -> D
        graph.addingAdjencyList("D", "J"); //D -> J
        graph.addingAdjencyList("E", "J"); //E -> J
        List<List<String>> routes = graph.getAllItinary("A", "J");

        /* 
        Trajets possibles :
        A -> B -> J
        A -> B -> E -> D -> J
        A -> B -> E -> J
        A -> B -> C -> J
        */ 

        System.out.println("Trajets possibles :");
        for (List<String> route : routes) {
            System.out.println(route);
        }
    }
}
