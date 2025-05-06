package fr.u_paris.gla.tuktuk.idfm;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.utils.GPS;

public class Itinerary {

    // Classe représentant une liaison entre deux stations
    public static class Edge {
        public StopEntry destination; // station d'arrivée
        float weight; // distance
        int minute; // durée en minutes
        int second; // durée en secondes
        public TransportInfo info; // informations sur le transport(ligne, type de transport)

        /**
         * Constructeur de la classe Edge
         */
        Edge(StopEntry destination, float weight, int minute, int second, TransportInfo info) {
            this.destination = destination;
            this.weight = weight;
            this.minute = minute;
            this.second = second;
            this.info = info;
        }
    }

    // Classe représentant les infos sur le transport
    public static class TransportInfo {
        public String line; // Nom de la ligne
        public String type; // Type de transport (BUS, METRO, RER, etc.)
        public String color; // Couleur de la ligne

        /**
         * Constructeur de la classe TransportInfo
         */
        TransportInfo(String l, String t, String c) {
            line = l;
            type = t;
            color = c;
        }
    }

    // Classe représentant une partie du trajet, fonctionne comme une liste chainée
    // Contient toutes les infos sur le trajet et la durée
    public static class PathState {
        public StopEntry stop; // Station actuelle
        public int totalTime; // durée cumulée
        public int totalPenalty; // pénalités cumulées
        public TransportInfo transport; // infos sur le transport
        public PathState previousState; // état précédent

        // Infos du segment emprunté pour arriver ici
        public int minute;
        public int second;
        public float weight;

        /**
         * Constructeur de la classe PathState
         */
        PathState(StopEntry stop, int totalTime, int totalPenalty, TransportInfo transport,
                PathState previous, StopEntry from, int minute, int second, float weight) {
            this.stop = stop;
            this.totalTime = totalTime;
            this.totalPenalty = totalPenalty;
            this.transport = transport;
            this.previousState = previous;

            this.minute = minute;
            this.second = second;
            this.weight = weight;
        }

        /**
         * Retourne le temps total du trajet
         */
        public int getTotalTime() {
            return totalTime + totalPenalty;
        }
    }

    // Constantes pour la fusion des stations et la distance de marche
    private static final double MERGE_DISTANCE_KM = 0.2;
    private static final double PEDESTRIAN_RANGE_KM = 0.4;
    private static final int PEDESTRIAN_SPEED_KMH = 4;

    // Attributs de la classe Itinerary
    private Map<StopEntry, List<Edge>> adjencyList = new HashMap<>();
    private Map<String, StopEntry> stations = new HashMap<>();
    private Map<String, List<StopEntry>> spatialIndex = new HashMap<>();

    // Compteurs pour le nombre de merges et de connections piétonnes
    private int mergecount = 0;
    private int aPiedCounter = 0;

    /**
     * Fonction qui donne la clé spatiale pour indexer les stations
     * Sert à regrouper les stations proches en utilisant une matrice factice en
     * fonction des coordonnées
     * 
     * @param latitude  Latitude de la station
     * @param longitude Longitude de la station
     * @return La clé spatiale sous forme de chaîne de caractères
     * 
     */
    private String getSpatialKey(double latitude, double longitude) {
        int latKey = (int) (latitude / (MERGE_DISTANCE_KM / 111.0));
        int lonKey = (int) (longitude / (MERGE_DISTANCE_KM / 85.0));
        return latKey + "," + lonKey;
    }

    /**
     * Fonction qui donne la clé de transition pour indexer les transitions entre
     * stations
     * 
     * @param from Station de départ
     * @param to   Station d'arrivée
     * @param line Ligne de transport
     * @return La clé de transition sous forme de chaîne de caractères
     */
    private String makeTransitionKey(StopEntry from, StopEntry to, String line) {
        return from.lname + "->" + to.lname + "@" + line;
    }

    /**
     * Fonction qui retourne les stations proches d'une station donnée
     * 
     * @param lat      Latitude de la station
     * @param lon      Longitude de la station
     * @param radiusKm Rayon de recherche en km
     * @return Liste des stations proches
     */
    private List<StopEntry> getNearbyStops(double lat, double lon, double radiusKm) {
        int radiusInCells = (int) Math.ceil(radiusKm / MERGE_DISTANCE_KM);
        Set<StopEntry> result = new HashSet<>();

        for (int dx = -radiusInCells; dx <= radiusInCells; dx++) {
            for (int dy = -radiusInCells; dy <= radiusInCells; dy++) {
                double neighborLat = lat + dy * (MERGE_DISTANCE_KM / 111.0);
                double neighborLon = lon + dx * (MERGE_DISTANCE_KM / 85.0);
                String neighborKey = getSpatialKey(neighborLat, neighborLon);
                result.addAll(spatialIndex.getOrDefault(neighborKey, Collections.emptyList()));
            }
        }

        return new ArrayList<>(result);
    }

    /**
     * Fonction qui retourne une station existante si les coordonnées données sont
     * trop proche ou en crée une nouvelle si besoin
     * Sert à merge les stations trop proches
     * 
     * @param name      Nom de la station
     * @param latitude  Latitude de la station
     * @param longitude Longitude de la station
     * @return La station existante ou nouvellement créée
     */
    public StopEntry getOrCreateStopEntry(String name, double latitude, double longitude) {
        String key = getSpatialKey(latitude, longitude);

        List<StopEntry> candidates = getNearbyStops(latitude, longitude, MERGE_DISTANCE_KM);

        for (StopEntry existing : candidates) {
            if (GPS.distance(latitude, longitude, existing.latitude, existing.longitude) <= MERGE_DISTANCE_KM) {
                mergecount++;
                return existing;
            }

        }

        StopEntry newStop = new StopEntry(name.trim(), latitude, longitude);
        stations.put(String.format("%s@%.5f,%.5f", name.trim(), latitude, longitude), newStop);
        spatialIndex.computeIfAbsent(key, k -> new ArrayList<>()).add(newStop);
        return newStop;
    }

    /**
     * Ajoute une liaison entre deux stations dans la liste d'adjacence
     * 
     * @param station        Station de départ
     * @param adjencyStation Station d'arrivée
     * @param weight         Poids de la liaison
     * @param minute         Durée en minutes
     * @param second         Durée en secondes
     * @param info           Infos sur le transport
     */
    public void addingAdjencyList(StopEntry station, StopEntry adjencyStation, float weight, int minute, int second,
            TransportInfo info) {
        if (!adjencyList.containsKey(station)) {
            adjencyList.put(station, new ArrayList<>());
        }
        for (Edge edge : adjencyList.get(station)) {
            if (edge.destination.equals(adjencyStation) && edge.info.line.equals(info.line)) {
                return;
            }
        }
        adjencyList.get(station).add(new Edge(adjencyStation, weight, minute, second, info));
    }

    /**
     * Ajoute des connexions piétonnes entre les stations proches
     * 
     * @param maxDistanceKm Distance maximale pour ajouter une connexion piétonne
     * @param speedKmH      Vitesse de marche en km/h
     */
    public void addPedestrianConnections(double maxDistanceKm, int speedKmH) {
        System.out.println("Ajout de connections piétonnes entre stations à moins de " + maxDistanceKm
                + " km avec une vitesse de " + speedKmH + " km/h");

        for (StopEntry from : stations.values()) {
            List<StopEntry> neighbors = getNearbyStops(from.latitude, from.longitude, maxDistanceKm);

            for (StopEntry to : neighbors) {
                if (!from.equals(to)) {
                    double dist = GPS.distance(from.latitude, from.longitude, to.latitude, to.longitude);
                    if (dist <= maxDistanceKm) {
                        int timeSec = (int) ((dist / speedKmH) * 3600);
                        addingAdjencyList(from, to, (float) dist, timeSec / 60, timeSec % 60,
                                new TransportInfo("", "MARCHE", ""));
                        addingAdjencyList(to, from, (float) dist, timeSec / 60, timeSec % 60,
                                new TransportInfo("", "MARCHE", ""));
                        aPiedCounter++;
                    }
                }
            }
        }
    }

    /**
     * Fonction qui retourne la liste d'adjacence pour chaque station
     * 
     * @return La liste d'adjacence
     */
    public Map<StopEntry, List<Edge>> getAdjencyList() {
        return adjencyList;
    }

    /**
     * Renvoie map ligne,type pour une station donnée
     */
    public Map<String, String> getLineAtStop(StopEntry stop) {
        List<Edge> edges = adjencyList.get(stop);
        if (edges == null)
            return Collections.emptyMap();

        return edges.stream()
                .filter(e -> !"MARCHE".equalsIgnoreCase(e.info.type))
                .collect(Collectors.toMap(
                        e -> e.info.line, // nom de la ligne
                        e -> e.info.type, // type de transport (BUS, METRO…)
                        (t1, t2) -> t1 // en cas de doublon de ligne, on garde le premier
                ));
    }

    /**
     * Fonction qui parse le fichier CSV et crée la liste d'adjacence
     * 
     * @param file          Chemin du fichier CSV
     * @param stationFilter Filtre pour les stations à inclure
     */
    public void parseFile(String file, String stationFilter) {
        System.out.println(file);
        System.out.println("parse file");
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
        System.out.println("Nombre de stations: " + stations.size());
        System.out.println("Nombre de merges: " + mergecount);

        addPedestrianConnections(PEDESTRIAN_RANGE_KM, PEDESTRIAN_SPEED_KMH);
        System.out.println("Nombre de connections piétonnes: " + aPiedCounter);
    }

    /**
     * Fonction qui parse une ligne du fichier CSV et ajoute la liaison à la liste
     * d'adjacence
     * 
     * @param line          Ligne à parser
     * @param stationFilter Filtre pour les stations
     */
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
                String type = parts[7].trim().toLowerCase();
                String color = parts[10].trim();

                String[] duree = parts[6].trim().split(":");
                int min = Integer.parseInt(duree[0]);
                int sec = Integer.parseInt(duree[1]);

                float dist = Float.parseFloat(parts[8].trim());

                StopEntry from = getOrCreateStopEntry(startStation, latStart, lonStart);
                StopEntry to = getOrCreateStopEntry(endStation, latEnd, lonEnd);

                if (stationFilter.isEmpty() || startStation.equalsIgnoreCase(stationFilter)
                        || endStation.equalsIgnoreCase(stationFilter)) {
                    addingAdjencyList(from, to, dist, min, sec, new TransportInfo(lineNumber, type, color));
                }
            }
        } catch (Exception e) {
            System.out.println("Erreur parseLine: " + line + " => " + e.getMessage());
        }
    }

    /**
     * Fonction qui retourne une copie de la liste des stations
     *
     * @return La liste des stations du graphe
     */
    public List<StopEntry> getAllStops() {
        return new ArrayList<>(stations.values());
    }

    /**
     * Fonction qui affiche la liste d'adjacence d'une station
     */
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
     * Calcule le ratio de similarité entre deux chemins en comparant les segments,
     * en ignorant les segments à pied.
     * 
     * @param path1 Premier chemin
     * @param path2 Deuxième chemin
     * @return Un ratio entre 0.0 (aucun segment en commun) et 1.0 (identiques hors
     *         MARCHE)
     */
    public static double computeSimilarityRatio(PathState path1, PathState path2) {
        Set<String> segments1 = extractSegments(path1);
        Set<String> segments2 = extractSegments(path2);

        if (segments1.isEmpty() || segments2.isEmpty())
            return 0.0;

        Set<String> intersection = new HashSet<>(segments1);
        intersection.retainAll(segments2);

        int common = intersection.size();
        int total = Math.max(segments1.size(), segments2.size());

        return (double) common / total;
    }

    /**
     * Extrait les segments (from→to@line) d'un chemin sous forme de chaînes,
     * en excluant les segments de type "MARCHE" ou "WALK".
     */
    private static Set<String> extractSegments(PathState path) {
        Set<String> segments = new HashSet<>();
        PathState current = path;

        while (current != null && current.previousState != null) {
            String type = current.transport.type.toLowerCase();
            if (!type.equals("marche") && !type.equals("walk")) {
                String segment = current.previousState.stop.lname + "->" + current.stop.lname + "@"
                        + current.transport.line;
                segments.add(segment);
            }
            current = current.previousState;
        }

        return segments;
    }

    /**
     * Fonction qui calcule la distance entre deux stations en utilisant une clé
     * spatiale
     * 
     * @param from Station de départ
     * @param to   Station d'arrivée
     * @return La distance entre les deux stations
     */
    public int approximateDistanceKeyScore(StopEntry from, StopEntry to) {
        String key1 = getSpatialKey(from.latitude, from.longitude);
        String key2 = getSpatialKey(to.latitude, to.longitude);

        String[] parts1 = key1.split(",");
        String[] parts2 = key2.split(",");

        int dx = Integer.parseInt(parts1[0]) - Integer.parseInt(parts2[0]);
        int dy = Integer.parseInt(parts1[1]) - Integer.parseInt(parts2[1]);

        // Distance en "cases" (équivalent grossier à 200m/case)
        return dx * dx + dy * dy;
    }

    private boolean hasBacktrackingLoop(PathState path) {
        PathState current = path;
        Set<String> visitedTransitions = new HashSet<>();

        while (current != null && current.previousState != null) {
            String forward = current.previousState.stop.lname + "->" + current.stop.lname + "@"
                    + current.transport.line;
            String backward = current.stop.lname + "->" + current.previousState.stop.lname + "@"
                    + current.transport.line;

            if (visitedTransitions.contains(backward)) {
                return true; // Aller-retour détecté sur la même ligne
            }

            visitedTransitions.add(forward);
            current = current.previousState;
        }

        return false;
    }

    /**
     * Fonction qui trouve les K chemins distincts entre deux stations
     * 
     * @param source      Station de départ
     * @param destination Station d'arrivée
     * @param maxPaths    Nombre maximum de chemins à trouver
     * @return Liste des chemins trouvés
     */
    public List<PathState> findTopKDistinctPaths(StopEntry source, StopEntry destination, int maxPaths) {
        PriorityQueue<PathState> queue = new PriorityQueue<>(
                Comparator.comparingInt(p -> p.totalTime + p.totalPenalty
                        + (int) (0.6 * approximateDistanceKeyScore(p.stop, destination))));

        Map<StopEntry, Integer> visitCount = new HashMap<>();
        List<PathState> finalPaths = new ArrayList<>();
        int shortestDuration = Integer.MAX_VALUE;
        int idleCounter = 0;

        queue.add(new PathState(source, 0, 0, new TransportInfo("", "MARCHE", ""),
                null, null, 0, 0, 0f));

        while (!queue.isEmpty() && finalPaths.size() < maxPaths) {
            if (idleCounter > 200000 && !finalPaths.isEmpty()) {
                System.out.println("Trop d'itérations sans résultat, abandon");
                break;
            }
            // System.out.println("Taille de la queue: " + queue.size() + " idleC:" +
            // idleCounter);
            PathState current = queue.poll();

            int visits = visitCount.getOrDefault(current.stop, 0);
            if (visits >= 100) {
                idleCounter++;
                continue;
            }

            visitCount.put(current.stop, visits + 1);

            if (current.stop.equals(destination)) {
                int currentDuration = current.totalTime + current.totalPenalty;

                if (shortestDuration == Integer.MAX_VALUE) {
                    shortestDuration = currentDuration;
                }

                // Vérification de durée : +30% max
                if (currentDuration > shortestDuration * 1.30) {
                    idleCounter++;
                    System.out.println("Durée trop longue, chemin rejeté" + currentDuration + " s id: " + idleCounter);
                    continue;
                }

                // Rejet des allers-retours simples
                if (hasBacktrackingLoop(current)) {
                    idleCounter++;
                    System.out.println("Aller-retour détecté, chemin rejeté id :" + idleCounter);
                    continue;
                }

                // Vérification de diversité
                boolean isDiverse = true;
                for (PathState previous : finalPaths) {
                    double similarity = computeSimilarityRatio(current, previous);
                    if (similarity > 0.60) {
                        idleCounter++;
                        isDiverse = false;
                        break;
                    }
                }

                if (isDiverse) {
                    finalPaths.add(current);
                    idleCounter = 0; // reset compteur d'inactivité
                    System.out.println("Chemin ajouté (" + finalPaths.size() + "/" + maxPaths + ") avec durée totale : "
                            + currentDuration + " s");
                } else {
                    idleCounter++;
                    if (idleCounter == 100) {
                        System.out.println("Idle 100 atteints");
                    }
                    if (idleCounter == 500) {
                        System.out.println("Idle 500 atteints");
                    }
                }

                continue;
            }

            List<Edge> edges = adjencyList.get(current.stop);
            if (edges != null) {
                for (Edge edge : edges) {
                    int travelTime = edge.minute * 60 + edge.second;
                    int penalty = 0;
                    boolean changedLine = !current.transport.line.equals(edge.info.line);

                    if (changedLine && current.previousState != null) {
                        penalty = NetworkFormat.getTransferPenaltySeconds(edge.info.type);
                    }

                    PathState next = new PathState(
                            edge.destination,
                            current.totalTime + travelTime,
                            current.totalPenalty + penalty,
                            edge.info,
                            current,
                            current.stop,
                            edge.minute,
                            edge.second,
                            edge.weight);

                    queue.add(next);
                }
            }
        }

        finalPaths.sort(Comparator.comparingInt(p -> p.totalTime + p.totalPenalty));
        return finalPaths;
    }

    /**
     * Fonction qui ajoute une station dans le graphe pour le début ou la fin du
     * trajet à calculer
     * Doit appelé removeTemporaryStop pour supprimer la station temporaire après
     * l'appel à dijkstra
     * 
     * @param lat  Latitude de la station
     * @param lon  Longitude de la station
     * @param name Nom de la station
     * @return La station existante ou nouvellement créée
     */
    public StopEntry addTemporaryStop(double lat, double lon, String name) {
        StopEntry temporaryStop = new StopEntry(name, lat, lon);
        String key = getSpatialKey(lat, lon);
        spatialIndex.computeIfAbsent(key, k -> new ArrayList<>()).add(temporaryStop);
        stations.put(name + "@" + lat + "," + lon, temporaryStop);

        int radiusInCells = (int) Math.ceil(0.4 / MERGE_DISTANCE_KM); // 500m
        for (int dx = -radiusInCells; dx <= radiusInCells; dx++) {
            for (int dy = -radiusInCells; dy <= radiusInCells; dy++) {
                double neighborLat = lat + dy * (MERGE_DISTANCE_KM / 111.0);
                double neighborLon = lon + dx * (MERGE_DISTANCE_KM / 85.0);
                String neighborKey = getSpatialKey(neighborLat, neighborLon);

                for (StopEntry to : spatialIndex.getOrDefault(neighborKey, Collections.emptyList())) {
                    if (!temporaryStop.equals(to)) {
                        double dist = GPS.distance(lat, lon, to.latitude, to.longitude);
                        if (dist <= 0.4) {
                            int timeSec = (int) ((dist / 4.0) * 3600); // 4 km/h
                            addingAdjencyList(temporaryStop, to, (float) dist, timeSec / 60, timeSec % 60,
                                    new TransportInfo("", "MARCHE", ""));
                            addingAdjencyList(to, temporaryStop, (float) dist, timeSec / 60, timeSec % 60,
                                    new TransportInfo("", "MARCHE", ""));
                        }
                    }
                }
            }
        }
        return temporaryStop;
    }

    /**
     * Fonction qui supprime une station temporaire du graphe
     * 
     * @param temporaryStop La station temporaire à supprimer
     */
    public void removeTemporaryStop(StopEntry temporaryStop) {
        if (temporaryStop == null)
            return;

        adjencyList.remove(temporaryStop);
        for (List<Edge> edges : adjencyList.values()) {
            edges.removeIf(edge -> edge.destination.equals(temporaryStop));
        }

        stations.values().removeIf(stop -> stop.equals(temporaryStop));
        for (List<StopEntry> bucket : spatialIndex.values()) {
            bucket.remove(temporaryStop);
        }
    }

    /**
     * Fonction qui renvoit la liste des stations dont le nom commence par
     * l'argument
     * 
     * @param prefix Le préfixe à rechercher
     * @return La liste des stations correspondantes
     */
    public List<StopEntry> findStopsStartingWith(String prefix) {
        List<StopEntry> results = new ArrayList<>();
        String lowerPrefix = prefix.toLowerCase();

        for (StopEntry stop : stations.values()) {
            if (stop.lname.toLowerCase().startsWith(lowerPrefix)) {
                results.add(stop);
            }
        }

        return results;
    }

    /**
     * Fonction qui renvoie la liste des stations dont le nom commence par
     * le préfixe donné et qui sont desservies par la ligne spécifiée.
     *
     * @param prefix Préfixe du nom de station (insensible à la casse)
     * @param line   Numéro de ligne (ex : "4", "D", "T1")
     * @return Liste des stations correspondantes
     */
    public List<StopEntry> findStopsStartingWithOnLine(String prefix, String line) {
        List<StopEntry> results = new ArrayList<>();
        String lowerPrefix = prefix.toLowerCase();
        String normalizedLine = line.trim().toLowerCase();

        for (StopEntry stop : stations.values()) {
            if (stop.lname.toLowerCase().startsWith(lowerPrefix)) {
                Map<String, String> lines = getLineAtStop(stop);
                for (String l : lines.keySet()) {
                    if (l.toLowerCase().equals(normalizedLine)) {
                        results.add(stop);
                        break;
                    }
                }
            }
        }

        return results;
    }

    /**
     * Trouve l'unique station connectée à `from` par la ligne donnée, différente de
     * `exclude`.
     * Retourne null s’il y a 0 ou plus d’un choix (≠ unique).
     */
    private StopEntry findSingleConnectedStop(StopEntry from, String line, String type, StopEntry exclude) {
        List<Edge> edges = adjencyList.getOrDefault(from, List.of());
        StopEntry result = null;
        int count = 0;

        for (Edge edge : edges) {
            if (edge.info.line.equalsIgnoreCase(line) && edge.info.type.equalsIgnoreCase(type)) {
                if (exclude != null && edge.destination.equals(exclude))
                    continue;
                result = edge.destination;
                count++;
            }
        }

        return count == 1 ? result : null;
    }

    /**
     * Reconstitue le chemin complet d'une ligne (par ex. ligne 14, type metro).
     * L'algorithme :
     * 1. Trouve une station appartenant à la ligne.
     * 2. Remonte vers le terminus "amont" en arrière (jusqu'à ce qu'il n'y ait plus
     * qu'une seule connexion sur cette ligne).
     * 3. Puis parcourt dans l'autre sens jusqu’au second terminus, en collectant
     * les stations visitées.
     *
     * @param lineName Nom de la ligne (ex: "14")
     * @param type     Type de transport (ex: "metro", "rer", "bus")
     * @return Liste ordonnée des stations de la ligne du terminus amont au terminus
     *         aval.
     */
    public List<StopEntry> getLinePath(String lineName, String type) {
        // Étape 1 : trouver un point de départ
        StopEntry anyStart = null;

        for (Map.Entry<StopEntry, List<Edge>> entry : adjencyList.entrySet()) {
            for (Edge edge : entry.getValue()) {
                if (edge.info.line.equalsIgnoreCase(lineName) && edge.info.type.equalsIgnoreCase(type)) {
                    anyStart = entry.getKey();
                    break;
                }
            }
            if (anyStart != null)
                break;
        }

        if (anyStart == null)
            return List.of(); // ligne inconnue

        // Étape 2 : remonter vers le premier terminus
        StopEntry current = anyStart;
        StopEntry previous = null;
        while (true) {
            StopEntry predecessor = findSingleConnectedStop(current, lineName, type, previous);
            if (predecessor == null)
                break;
            previous = current;
            current = predecessor;
        }
        StopEntry terminus1 = current;

        // Étape 3 : avancer vers l’autre terminus en enregistrant le chemin
        List<StopEntry> linePath = new ArrayList<>();
        Set<StopEntry> visited = new HashSet<>();
        current = terminus1;
        previous = null;

        while (current != null && !visited.contains(current)) {
            linePath.add(current);
            visited.add(current);
            current = findSingleConnectedStop(current, lineName, type, previous);
            previous = linePath.get(linePath.size() - 1);
        }

        return linePath;
    }

    /**
     * Fonction qui renvoit le chemin entier calculer à partir de l'état final
     * 
     * @param finalState
     * @return La liste des PathState du chemin
     */
    public List<PathState> finalStatetoFullPath(PathState finalState) {
        List<PathState> path = new ArrayList<>();
        PathState step = finalState;

        while (step != null) {
            path.add(0, step);
            step = step.previousState;
        }

        return path;
    }

    /**
     * Fonction qui calcule le temps total de trajet à partir de la liste des
     * PathState
     * 
     * @param shortestPath La liste des PathState
     * @return Le temps total de trajet en secondes
     */
    public int calculateTotalTravelTime(List<PathState> shortestPath) {
        int totalTravelTime = 0;

        for (PathState p : shortestPath) {
            totalTravelTime += p.minute * 60 + p.second;
        }

        return totalTravelTime + shortestPath.get(shortestPath.size() - 1).totalPenalty;
    }

    /**
     * Fonction qui affiche le chemin à partir de l'état final
     * 
     * @param finalState L'état final du chemin
     */
    public void printPathFrom(PathState finalState) {
        List<PathState> path = finalStatetoFullPath(finalState);

        float totalDistance = 0;
        int totalTime = 0;
        String lastLine = "MARCHE";
        boolean first = true;

        for (PathState s : path) {
            int penalty = 0;
            if (!first && !lastLine.equals(s.transport.line)) {
                penalty = NetworkFormat.getTransferPenaltySeconds(s.transport.type);
                System.out.printf("Changement de %s vers %s : %ds (type %s)\n",
                        lastLine, s.transport.line, penalty, s.transport.type);
            }

            if (s.previousState != null) {
                System.out.printf("  Ligne %s : %s -> %s\n",
                        s.transport.line, s.previousState.stop.lname, s.stop.lname);
                System.out.printf("    |> Distance : %.2f km, Durée : %02d:%02d\n",
                        s.weight, s.minute, s.second);
            }

            totalDistance += s.weight;
            totalTime += s.minute * 60 + s.second + penalty;
            lastLine = s.transport.line;
            first = false;
        }

        int min = totalTime / 60;
        int sec = totalTime % 60;
        System.out.printf("Distance : %.2f km | Temps : %d min %d s (%ds)\n", totalDistance, min, sec, totalTime);
    }

    /**
     * Fonction qui affiche les 5 chemins les plus courts entre deux stations
     * 
     * @param paths La liste des chemins à afficher
     */
    public void printAllItineraries(List<PathState> paths) {
        if (paths == null || paths.isEmpty()) {
            System.out.println("Aucun chemin trouvé.");
            return;
        }

        paths.sort(Comparator.comparingInt(p -> p.getTotalTime())); // tri par coût total

        for (PathState finalState : paths) {
            System.out.printf("\n🔹 Chemin vers %s :\n", finalState.stop.lname);
            printPathFrom(finalState);
        }
    }
}
