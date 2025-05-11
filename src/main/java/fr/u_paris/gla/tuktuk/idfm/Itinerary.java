package fr.u_paris.gla.tuktuk.idfm;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.utils.GPS;
import fr.u_paris.gla.tuktuk.utils.SpatialCoordinateFinder;

/**
 * Représente un calculateur d'itinéraires sur un graphe de stations de
 * transport en commun, incluant les connexions piétonnes.
 */
public class Itinerary {

    /**
     * Représente une liaison entre deux stations, avec son poids (distance),
     * durée, et informations de transport.
     */
    public static class Edge {
        public StopEntry destination; // station d'arrivée
        float weight; // distance en kilomètres
        int minute; // durée en minutes
        int second; // durée en secondes
        public TransportInfo info; // informations sur le transport (ligne, type, couleur)

        /**
         * Constructeur d'une arête de graphe.
         *
         * @param destination station d'arrivée
         * @param weight      distance en kilomètres
         * @param minute      durée en minutes
         * @param second      durée en secondes
         * @param info        informations de transport associées
         */
        public Edge(StopEntry destination, float weight, int minute, int second, TransportInfo info) {
            this.destination = destination;
            this.weight = weight;
            this.minute = minute;
            this.second = second;
            this.info = info;
        }
    }

    /**
     * Contient les informations d'une ligne de transport : numéro, type et couleur.
     */
    public static class TransportInfo {
        public String line; // numéro de la ligne
        public String type; // type de transport (BUS, METRO, RER, MARCHE, etc.)
        public String color; // couleur de la ligne

        /**
         * Constructeur des informations de transport.
         *
         * @param l ligne (numéro ou identifiant)
         * @param t type de transport
         * @param c couleur de la ligne
         */
        public TransportInfo(String l, String t, String c) {
            line = l;
            type = t;
            color = c;
        }
    }

    /**
     * Représente un état dans le parcours d'un itinéraire, formant une liste
     * chaînée des étapes avec durée totale et pénalités.
     */
    public static class PathState {
        public StopEntry stop; // station actuelle
        public int totalTime; // durée cumulée (secondes)
        public int totalPenalty; // pénalités cumulées (secondes)
        public TransportInfo transport; // infos du transport utilisé pour arriver
        public PathState previousState; // état précédent dans le chemin

        public int minute; // durée du segment en minutes
        public int second; // durée du segment en secondes
        public float weight; // distance du segment en kilomètres

        /**
         * Constructeur d'un état de chemin.
         *
         * @param stop         station actuelle
         * @param totalTime    durée cumulée sans pénalités (secondes)
         * @param totalPenalty temps de pénalité cumulées (secondes)
         * @param transport    informations du transport emprunté pour arriver ici
         * @param previous     état précédent
         * @param from         station de départ du segment
         * @param minute       durée du segment en minutes
         * @param second       durée du segment en secondes
         * @param weight       distance du segment en kilomètres
         */
        public PathState(StopEntry stop, int totalTime, int totalPenalty, TransportInfo transport,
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
         * Retourne la durée totale du chemin en tenant compte des pénalités.
         *
         * @return durée totale en secondes
         */
        public int getTotalTime() {
            return totalTime + totalPenalty;
        }
    }

    private static final double MERGE_DISTANCE_KM = 0.2;
    private static final double PEDESTRIAN_RANGE_KM = 0.4;
    private static final int PEDESTRIAN_SPEED_KMH = 4;

    private Map<StopEntry, List<Edge>> adjencyList = new HashMap<>();
    private Map<String, StopEntry> stations = new HashMap<>();
    private static SpatialCoordinateFinder finder = new SpatialCoordinateFinder();

    private int aPiedCounter = 0; // compteur de connexions piétonnes ajoutées

    /**
     * Ajoute une liaison dirigée entre deux stations dans la liste d'adjacence.
     * Évite les doublons pour une même ligne.
     *
     * @param station        station de départ
     * @param adjencyStation station d'arrivée
     * @param weight         distance en kilomètres
     * @param minute         durée en minutes
     * @param second         durée en secondes
     * @param info           informations de transport
     */
    private void addingAdjencyList(StopEntry station, StopEntry adjencyStation, float weight, int minute, int second,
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
     * Ajoute des connexions piétonnes entre toutes les paires de stations distantes
     * de moins de maxDistanceKm.
     *
     * @param maxDistanceKm distance maximale pour marcher (km)
     * @param speedKmH      vitesse de marche (km/h)
     */
    private void addPedestrianConnections(double maxDistanceKm, int speedKmH) {
        System.out.println("Ajout de connections piétonnes entre stations à moins de " + maxDistanceKm
                + " km avec une vitesse de " + speedKmH + " km/h");

        for (StopEntry from : stations.values()) {
            List<StopEntry> neighbors = finder.getNearbyStops(from.latitude, from.longitude, maxDistanceKm);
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
     * Retourne pour une station donnée la map ligne→type, en excluant la marche.
     *
     * @param stop station à interroger
     * @return map ligne → type de transport
     */
    public Map<String, String> getLineAtStop(StopEntry stop) {
        List<Edge> edges = adjencyList.get(stop);
        if (edges == null)
            return Collections.emptyMap();

        return edges.stream()
                .filter(e -> !"MARCHE".equalsIgnoreCase(e.info.type))
                .collect(Collectors.toMap(
                        e -> e.info.line,
                        e -> e.info.type,
                        (t1, t2) -> t1));
    }

    /**
     * Lit un fichier CSV de traces et construit le graphe de stations et de
     * liaisons.
     *
     * @param file          chemin du fichier CSV
     * @param stationFilter filtre facultatif sur le nom de station
     */
    public void parseFile(String file, String stationFilter) {
        this.adjencyList.clear();
        aPiedCounter = 0;
        finder.mergecount = 0;
        System.out.println(file);
        aPiedCounter = 0;
        finder.mergecount = 0;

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
        System.out.println("Nombre de stations: " + this.stations.size());
        System.out.println("nombre de liste adgency liste " + this.adjencyList.size());
        System.out.println("Nombre de merges: " + finder.mergecount);

        addPedestrianConnections(PEDESTRIAN_RANGE_KM, PEDESTRIAN_SPEED_KMH);
        System.out.println("Nombre de connections piétonnes: " + aPiedCounter);
    }

    /**
     * Parse une ligne CSV pour en extraire une arête et l'ajouter au graphe.
     *
     * @param line          chaîne CSV à parser
     * @param stationFilter nom de station à filtrer (vide = aucun filtre)
     */
    private void parseLine(String line, String stationFilter) {
        try {
            line = line.replace("\"", "").trim();
            String[] parts = line.split(";");
            if (parts.length >= 9) {
                String lineNumber = parts[0].trim();
                String startStation = parts[2].trim();
                String endStation = parts[4].trim();
                String[] coordStart = parts[3].split(",");
                String[] coordEnd = parts[5].split(",");
                double latStart = Double.parseDouble(coordStart[1].trim());
                double lonStart = Double.parseDouble(coordStart[0].trim());
                double latEnd = Double.parseDouble(coordEnd[1].trim());
                double lonEnd = Double.parseDouble(coordEnd[0].trim());
                String type = parts[7].trim().toLowerCase();
                String color = parts[10].trim();
                String[] duree = parts[6].trim().split(":");
                int min = Integer.parseInt(duree[0]);
                int sec = Integer.parseInt(duree[1]);
                float dist = Float.parseFloat(parts[8].trim());

                StopEntry from = finder.getOrCreateStopEntry(startStation, latStart, lonStart, stations);
                StopEntry to = finder.getOrCreateStopEntry(endStation, latEnd, lonEnd, stations);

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
     * Retourne la liste de toutes les stations du graphe.
     *
     * @return nouvelle liste des objets StopEntry
     */
    public List<StopEntry> getAllStops() {
        return new ArrayList<>(stations.values());
    }

    /**
     * Calcule le ratio de similarité entre deux chemins en comparant leurs segments
     * hors marche.
     *
     * @param path1 premier chemin
     * @param path2 second chemin
     * @return ratio entre 0.0 et 1.0
     */
    private static double computeSimilarityRatio(PathState path1, PathState path2) {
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
     * Extrait les segments de transport (ignores les segments MARCHE) d'un chemin.
     *
     * @param path chemin à analyser
     * @return ensemble de chaînes "stationA->stationB"
     */
    private static Set<String> extractSegments(PathState path) {
        Set<String> segments = new HashSet<>();
        PathState current = path;
        while (current != null && current.previousState != null) {
            String type = current.transport.type.toLowerCase();
            if (!type.equals("marche") && !type.equals("walk")) {
                String segment = current.previousState.stop.lname + "->" + current.stop.lname;
                segments.add(segment);
            }
            current = current.previousState;
        }
        return segments;
    }

    /**
     * Approxime la distance au carré entre deux stations via leur clé spatiale.
     *
     * @param from station de départ
     * @param to   station d'arrivée
     * @return distance approchée au carré (entier)
     */
    private int approximateDistanceKeyScore(StopEntry from, StopEntry to) {
        String key1 = SpatialCoordinateFinder.getSpatialKey(from.latitude, from.longitude);
        String key2 = SpatialCoordinateFinder.getSpatialKey(to.latitude, to.longitude);
        String[] parts1 = key1.split(",");
        String[] parts2 = key2.split(",");
        int dx = Integer.parseInt(parts1[0]) - Integer.parseInt(parts2[0]);
        int dy = Integer.parseInt(parts1[1]) - Integer.parseInt(parts2[1]);
        return dx * dx + dy * dy;
    }

    /**
     * Détecte un aller-retour simple sur le même parcours.
     *
     * @param path état final du chemin
     * @return true si un aller-retour a été détecté
     */
    private boolean hasBacktrackingLoop(PathState path) {
        PathState current = path;
        Set<String> visitedTransitions = new HashSet<>();
        while (current != null && current.previousState != null) {
            String forward = current.previousState.stop.lname + "->" + current.stop.lname + "@"
                    + current.transport.line;
            String backward = current.stop.lname + "->" + current.previousState.stop.lname + "@"
                    + current.transport.line;
            if (visitedTransitions.contains(backward)) {
                return true;
            }
            visitedTransitions.add(forward);
            current = current.previousState;
        }
        return false;
    }

    /**
     * Calcule les K chemins distincts les plus rapides entre deux stations,
     * en évitant les boucles et en introduisant des pénalités de correspondance.
     *
     * @param source      station de départ
     * @param destination station d'arrivée
     * @param maxPaths    nombre maximal de chemins à trouver
     * @return liste des états finaux des K meilleurs chemins
     */
    public List<PathState> findTopKDistinctPaths(StopEntry source, StopEntry destination, int maxPaths) {
        PriorityQueue<PathState> queue = new PriorityQueue<>(
                Comparator.comparingInt(p -> p.totalTime + p.totalPenalty
                        + (int) (0.5 * approximateDistanceKeyScore(p.stop, destination))));
        Map<StopEntry, Integer> visitCount = new HashMap<>();
        List<PathState> finalPaths = new ArrayList<>();
        int shortestDuration = Integer.MAX_VALUE;
        int idleCounter = 0;

        queue.add(new PathState(source, 0, 0, new TransportInfo("", "MARCHE", ""),
                null, null, 0, 0, 0f));

        while (!queue.isEmpty() && finalPaths.size() < maxPaths) {
            if (idleCounter > 200000 && !finalPaths.isEmpty()) {
                System.out.println("Trop d'itérations sans résultat, on retourne ce qu'on a trouvé");
                break;
            }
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
                if (currentDuration > shortestDuration * 1.30) {
                    idleCounter++;
                    continue;
                }
                if (hasBacktrackingLoop(current)) {
                    idleCounter++;
                    continue;
                }
                boolean isDiverse = true;
                for (PathState previous : finalPaths) {
                    double similarity = computeSimilarityRatio(current, previous);
                    if (similarity > 0.7) {
                        idleCounter++;
                        isDiverse = false;
                        break;
                    }
                }
                if (isDiverse) {
                    finalPaths.add(current);
                    idleCounter = 0;
                    System.out.println("Chemin ajouté (" + finalPaths.size() + "/" + maxPaths + ") avec durée totale : "
                            + currentDuration + " s");
                } else {
                    idleCounter++;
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
     * Ajoute une station temporaire (par ex. point de départ/arrivée manuel) au
     * graphe, puis génère les connexions piétonnes vers les stations existantes.
     *
     * @param lat  latitude de la station temporaire
     * @param lon  longitude de la station temporaire
     * @param name étiquette unique de la station
     * @return l'objet StopEntry créé ou existant
     */
    public StopEntry addTemporaryStop(double lat, double lon, String name) {
        StopEntry temporaryStop = new StopEntry(name, lat, lon);
        String key = SpatialCoordinateFinder.getSpatialKey(lat, lon);
        finder.computeIfAbsent(key, k -> new ArrayList<>()).add(temporaryStop);
        stations.put(name + "@" + lat + "," + lon, temporaryStop);

        int radiusInCells = (int) Math.ceil(0.4 / MERGE_DISTANCE_KM);
        for (int dx = -radiusInCells; dx <= radiusInCells; dx++) {
            for (int dy = -radiusInCells; dy <= radiusInCells; dy++) {
                double neighborLat = lat + dy * (MERGE_DISTANCE_KM / 111.0);
                double neighborLon = lon + dx * (MERGE_DISTANCE_KM / 85.0);
                String neighborKey = SpatialCoordinateFinder.getSpatialKey(neighborLat, neighborLon);
                for (StopEntry to : finder.getOrDefault(neighborKey, Collections.emptyList())) {
                    if (!temporaryStop.equals(to)) {
                        double dist = GPS.distance(lat, lon, to.latitude, to.longitude);
                        if (dist <= 0.4) {
                            int timeSec = (int) ((dist / 4.0) * 3600);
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
     * Supprime une station temporaire du graphe et toutes ses connexions.
     *
     * @param temporaryStop station temporaire à retirer
     */
    public void removeTemporaryStop(StopEntry temporaryStop) {
        if (temporaryStop == null)
            return;
        adjencyList.remove(temporaryStop);
        for (List<Edge> edges : adjencyList.values()) {
            edges.removeIf(edge -> edge.destination.equals(temporaryStop));
        }
        stations.values().removeIf(stop -> stop.equals(temporaryStop));
        for (List<StopEntry> bucket : finder.values()) {
            bucket.remove(temporaryStop);
        }
    }

    /**
     * Recherche toutes les stations dont le nom commence par le préfixe donné
     * (insensible à la casse).
     *
     * @param prefix préfixe à rechercher
     * @return liste des stations correspondantes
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
     * Recherche une station précise en fonction de son nom et de la ligne.
     *
     * @param name nom (ou début du nom) de la station
     * @param line numéro ou identifiant de la ligne
     * @return la station trouvée ou null si aucune
     */
    public StopEntry findStopWithNameAndLine(String name, String line) {
        System.out.println("Recherche de la station " + name + " sur la ligne " + line);
        String lowerName = name.toLowerCase();
        String normalizedLine = line.trim().toLowerCase();
        for (StopEntry stop : stations.values()) {
            if (stop.lname.toLowerCase().startsWith(lowerName)) {
                Map<String, String> lines = getLineAtStop(stop);
                for (String l : lines.keySet()) {
                    if (l.toLowerCase().equals(normalizedLine)) {
                        System.out.println("Station trouvée: " + stop.lname + " sur la ligne " + l);
                        return stop;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Reconstruit une liste complète d'états PathState à partir de l'état final.
     *
     * @param finalState état final du chemin
     * @return liste ordonnée d'états depuis la source jusqu'à la destination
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
     * Affiche sur la console le détail d'un chemin à partir de l'état final.
     *
     * @param finalState état final du chemin à afficher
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
        int min = totalTime / 60, sec = totalTime % 60;
        System.out.printf("Distance : %.2f km | Temps : %d min %d s (%ds)\n",
                totalDistance, min, sec, totalTime);
    }

    /**
     * Affiche plusieurs itinéraires (top K) sur la console.
     *
     * @param paths liste des états finaux des itinéraires à afficher
     */
    public void printAllItineraries(List<PathState> paths) {
        if (paths == null || paths.isEmpty()) {
            System.out.println("Aucun chemin trouvé.");
            return;
        }
        paths.sort(Comparator.comparingInt(PathState::getTotalTime));
        for (PathState finalState : paths) {
            System.out.printf("\n🔹 Chemin vers %s :\n", finalState.stop.lname);
            printPathFrom(finalState);
        }
    }

}
