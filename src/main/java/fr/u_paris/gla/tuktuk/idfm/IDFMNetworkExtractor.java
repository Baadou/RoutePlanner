package fr.u_paris.gla.tuktuk.idfm;

import java.io.IOException;
import java.text.MessageFormat;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.u_paris.gla.tuktuk.utils.CSVTools;
import fr.u_paris.gla.tuktuk.utils.GPS;
import fr.u_paris.gla.tuktuk.utils.SpatialCoordinateFinder;

/**
 * Classe utilitaire pour extraire les données de tracés et d'arrêts du réseau
 * Île-de-France Mobilités et les exporter sous la forme d'un fichier CSV.
 */
public class IDFMNetworkExtractor {

    private static final Logger LOGGER = Logger.getLogger(IDFMNetworkExtractor.class.getName());

    private static final String TRACE_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/traces-des-lignes-de-transport-en-commun-idfm/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String STOPS_FILE_URL = "https://data.iledefrance-mobilites.fr/api/explore/v2.1/catalog/datasets/arrets-lignes/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";

    private static final int IDFM_TRACE_ID_INDEX = 0;
    private static final int IDFM_TRACE_SNAME_INDEX = 1;
    private static final int IDFM_TRACE_SHAPE_INDEX = 6;
    private static final int IDFM_TRACE_TYPE = 3;
    private static final int IDFM_TRACE_COLOR_INDEX = 4;

    private static final int IDFM_STOPS_RID_INDEX = 0;
    private static final int IDFM_STOPS_NAME_INDEX = 3;
    private static final int IDFM_STOPS_LON_INDEX = 4;
    private static final int IDFM_STOPS_LAT_INDEX = 5;

    private static final int GUESS_STOPS_BY_LINE = 5;
    private static final double QUARTER_KILOMETER = .25;

    private static final String[] stopsinexistantname = { "Calvaire", "Grange de Veaux", "Boissière", "l'Epine RD",
            "Les Ardoines RER", "Rue de Seine", "Le Parc", "Tennis", "l'Epine", "Saint Caprais", "Lotissement",
            "Petit Saint Vrain", "Eglise", "Monttessuy", "Baudelaire", "Trie-Château", "Lavilletertre", "Bouquin",
            "Route d'Evry", "Bois Minard" };
    private static final double[][] coordinatesinexitantstops = {
            { 48.965251375988444, 3.200407935545476 }, { 48.9915126146348, 3.168616802401073 },
            { 48.985664825200665, 3.164225755650225 }, { 48.535797251874804, 2.340341621064356 },
            { 48.779027819774555, 2.4080342169015547 }, { 48.684819445146836, 2.3830866543492726 },
            { 48.53888630762096, 2.3393409409720665 }, { 48.98846831525526, 3.165723933062196 },
            { 48.53647783176951, 2.343028736114271 }, { 48.54100673925779, 2.337255035551343 },
            { 48.54308733177421, 2.3233286545167116 }, { 48.53956241085522, 2.3235908950017623 },
            { 48.542030663436165, 2.333746823287856 }, { 48.68772360229202, 2.3846011023355533 },
            { 48.52479864358566, 2.374269923419303 }, { 49.2841040641117, 1.822601619337316 },
            { 49.19650064460307, 1.9300175926868197 }, { 48.560280584178685, 2.3189732340588067 },
            { 48.559311110094654, 2.3146356223328337 }, { 48.56327245678696, 2.3214687809983956 } };

    private static final List<StopEntry> stops = new ArrayList<>(GUESS_STOPS_BY_LINE);
    private static final Map<String, TraceEntry> traces = new HashMap<>();
    private static SpatialCoordinateFinder finder = new SpatialCoordinateFinder();

    /**
     * Extrait les tracés et les arrêts depuis les API IDFM et écrit un fichier CSV
     * complet à l'emplacement donné.
     *
     * @param destination chemin du fichier CSV de sortie
     */
    public static void extractIDFM(String destination) {
        try {
            CSVTools.readCSVFromURL(TRACE_FILE_URL, line -> addLine(line, traces));
        } catch (IOException | URISyntaxException e) {
            LOGGER.log(Level.SEVERE, "Erreur lecture des lignes", e);
        }

        try {
            CSVTools.readCSVFromURL(STOPS_FILE_URL, line -> addStop(line, traces, stops));
        } catch (IOException | URISyntaxException e) {
            LOGGER.log(Level.SEVERE, "Erreur lecture des arrêts", e);
        }

        cleanTraces(traces, stops);

        for (TraceEntry l : traces.values()) {
            l.cleanPaths();
            l.fillHoraire();
        }

        CSVStreamProvider provider = new CSVStreamProvider(traces.values().iterator());
        try {
            CSVTools.writeCSVToFile(destination,
                    Stream.iterate(provider.next(), t -> provider.hasNext(), t -> provider.next()));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, e, () -> MessageFormat.format("Could not write in file {0}", destination));
        }
    }

    /**
     * Nettoie la map des traces en retirant les lignes dont des arrêts n'ont pas
     * pu être résolus, après plusieurs passes de nettoyage.
     *
     * @param traces     map des traces indexées par identifiant
     * @param knownstops liste des arrêts connus et enrichis
     */
    private static void cleanTraces(Map<String, TraceEntry> traces, List<StopEntry> knownstops) {
        Set<String> toRemove = new HashSet<>();
        Map<String, TraceEntry> toReclean = new HashMap<>();

        add_notexistentStop(knownstops);

        for (Entry<String, TraceEntry> traceEntry : traces.entrySet()) {
            if (!cleanLine(traceEntry.getValue().getPaths())) {
                toReclean.put(traceEntry.getKey(), traceEntry.getValue());
            }
        }

        for (Entry<String, TraceEntry> traceEntry : toReclean.entrySet()) {
            if (!cleanLine(traceEntry.getValue().getPaths())) {
                LOGGER.severe(() -> MessageFormat.format("Missing stop for line {0}. Line will be removed",
                        traceEntry.getValue().lname));
                toRemove.add(traceEntry.getKey());
            }
        }

        toRemove.forEach(traces::remove);
    }

    /**
     * Ajoute des arrêts prédéfinis qui n'existent pas dans les données officielles
     * à la liste des arrêts connus.
     *
     * @param stops liste des arrêts à laquelle on souhaite ajouter ceux inexistants
     */
    public static void add_notexistentStop(List<StopEntry> stops) {
        if (stops == null)
            return;
        for (int i = 0; i < stopsinexistantname.length; i++) {
            double longitude = coordinatesinexitantstops[i][1];
            double latitude = coordinatesinexitantstops[i][0];
            StopEntry stop = new StopEntry(stopsinexistantname[i], latitude, longitude);
            stops.add(stop);
            String key = SpatialCoordinateFinder.getSpatialKey(latitude, longitude);
            finder.computeIfAbsent(key, k -> new ArrayList<>()).add(stop);
        }
    }

    /**
     * Nettoie une liste de chemins en tentant de résoudre les arrêts non
     * identifiés ou en ajoutant des candidats.
     *
     * @param list liste de chemins à nettoyer
     * @return true si tous les arrêts ont été résolus, false sinon
     */
    private static boolean cleanLine(List<Path> list) {
        boolean clean = true;
        for (Path path : list) {
            for (int i = 0; i < path.getSize(); i++) {
                if (path.getStop(i) instanceof UnidentifiedStopEntry unidentified) {
                    StopEntry resolved = unidentified.resolve();
                    if (resolved == null) {
                        unidentified.addAllCandidates(finder.getNearbyStops(unidentified.latitude,
                                unidentified.longitude, QUARTER_KILOMETER));
                        clean = false;
                    } else {
                        path.setStop(i, resolved);
                    }
                }
            }
        }
        return clean;
    }

    /**
     * Crée un nouvel arrêt à partir des données CSV, l'ajoute au spatial finder,
     * associe l'arrêt aux traces existantes, et l'ajoute à la liste des arrêts
     * connus.
     *
     * @param line   tableau de champs CSV décrivant un arrêt
     * @param traces map des traces existantes
     * @param stops  liste des arrêts connus à enrichir
     */
    private static void addStop(String[] line, Map<String, TraceEntry> traces, List<StopEntry> stops) {
        double latitude = Double.parseDouble(line[IDFM_STOPS_LAT_INDEX]),
                longitude = Double.parseDouble(line[IDFM_STOPS_LON_INDEX]);
        String name = line[IDFM_STOPS_NAME_INDEX];
        StopEntry entry = new StopEntry(name, latitude, longitude);
        String key = SpatialCoordinateFinder.getSpatialKey(latitude, longitude);
        finder.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        String rid = line[IDFM_STOPS_RID_INDEX];
        traces.computeIfPresent(rid, (k, trace) -> addCandidate(trace, entry));
        stops.add(entry);
    }

    /**
     * Parcourt tous les arrêts potentiellement inconnus d'une trace et tente
     * d'ajouter un arrêt connu comme candidat.
     *
     * @param trace trajet contenant des arrêts non identifiés
     * @param entry arrêt connu à tester comme candidat
     * @return la trace mise à jour
     */
    private static TraceEntry addCandidate(TraceEntry trace, StopEntry entry) {
        trace.getPaths().forEach(path -> path.iterator().forEachRemaining(unknown -> addCandidate(unknown, entry)));
        return trace;
    }

    /**
     * Ajoute un arrêt connu comme candidat à un arrêt non identifié si leur
     * distance est inférieure au seuil.
     *
     * @param unknown arrêt non identifié à enrichir
     * @param entry   arrêt connu servant de candidat
     */
    private static void addCandidate(StopEntry unknown, StopEntry entry) {
        if (unknown instanceof UnidentifiedStopEntry unidentified) {
            if (GPS.distance(entry.latitude, entry.longitude, unidentified.latitude,
                    unidentified.longitude) < QUARTER_KILOMETER) {
                unidentified.addCandidate(entry);
            }
        }
    }

    /**
     * Construit et ajoute une trace à partir d'une ligne CSV de tracé.
     *
     * @param line   champs CSV décrivant un tracé
     * @param traces map des traces à enrichir
     */
    private static void addLine(String[] line, Map<String, TraceEntry> traces) {
        TraceEntry entry = new TraceEntry(line[IDFM_TRACE_SNAME_INDEX], line[IDFM_TRACE_TYPE],
                line[IDFM_TRACE_COLOR_INDEX]);
        List<List<StopEntry>> paths = buildPaths(line[IDFM_TRACE_SHAPE_INDEX]);
        paths.forEach(entry::addPath);
        if (!paths.isEmpty()) {
            traces.put(line[IDFM_TRACE_ID_INDEX], entry);
        }
    }

    /**
     * Parse la chaîne JSON de coordonnées et reconstruit la liste de chemins.
     *
     * @param pathsJSON JSON contenant les tableaux de coordonnées
     * @return liste de chemins, chaque chemin étant une liste d'arrêts
     */
    private static List<List<StopEntry>> buildPaths(String pathsJSON) {
        List<List<StopEntry>> all = new ArrayList<>();
        try {
            JSONObject json = new JSONObject(pathsJSON);
            JSONArray paths = json.getJSONArray("coordinates");
            for (int i = 0; i < paths.length(); i++) {
                JSONArray path = paths.getJSONArray(i);
                List<StopEntry> stopsPath = new ArrayList<>();
                for (int j = 0; j < path.length(); j++) {
                    JSONArray coord = path.getJSONArray(j);
                    stopsPath.add(UnidentifiedStopEntry.createuidentified(coord.getDouble(1),
                            coord.getDouble(0)));
                }
                all.add(stopsPath);
            }
        } catch (JSONException e) {
            LOGGER.log(Level.FINE, e, () -> MessageFormat.format("Invalid json element {0}", pathsJSON));
        }
        return all;
    }
}
