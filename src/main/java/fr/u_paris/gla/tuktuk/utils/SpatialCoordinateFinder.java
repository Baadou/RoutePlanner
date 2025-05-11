package fr.u_paris.gla.tuktuk.utils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public class SpatialCoordinateFinder {
    private Map<String, List<StopEntry>> spatialIndex = new HashMap<>();
    private static final double MERGE_DISTANCE_KM = 0.2;
    public int mergecount = 0;

    /**
     * Fonction qui retourne les stations proches d'une station donnée
     * 
     * @param lat      Latitude de la station
     * @param lon      Longitude de la station
     * @param radiusKm Rayon de recherche en km
     * @return Liste des stations proches
     */
    public List<StopEntry> getNearbyStops(double lat, double lon, double radiusKm) {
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
     * Fonction qui donne la clé spatiale pour indexer les stations
     * Sert à regrouper les stations proches en utilisant une matrice factice en
     * fonction des coordonnées
     * 
     * @param latitude  Latitude de la station
     * @param longitude Longitude de la station
     * @return La clé spatiale sous forme de chaîne de caractères
     * 
     */
    public static String getSpatialKey(double latitude, double longitude) {
        int latKey = (int) (latitude / (MERGE_DISTANCE_KM / 111.0));
        int lonKey = (int) (longitude / (MERGE_DISTANCE_KM / 85.0));
        return latKey + "," + lonKey;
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
    public StopEntry getOrCreateStopEntry(String name, double latitude, double longitude,
            Map<String, StopEntry> stations) {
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
     * Fonction qui vérifie s'il existe une station identifiée ayant les mêmes
     * coordonnées
     * que la station non identifiée.
     * Si c'est le cas, on retourne la station ; sinon, on retourne un Optional
     * vide.
     *
     * @param unidentified La station non identifiée
     * @return Optional<StopEntry> La station identifiée correspondante, ou un
     *         Optional vide si aucune correspondance n'est trouvée
     */

    public Optional<StopEntry> getStopEntryAndAdd(StopEntry unidentified) {
        String key = getSpatialKey(unidentified.latitude, unidentified.longitude);

        List<StopEntry> candidates = getNearbyStops(unidentified.latitude, unidentified.longitude, MERGE_DISTANCE_KM);

        for (StopEntry existing : candidates) {
            if (GPS.distance(unidentified.latitude, unidentified.longitude, existing.latitude,
                    existing.longitude) == 0) {
                return Optional.of(existing);
            }

        }
        spatialIndex.computeIfAbsent(key, k -> new ArrayList<StopEntry>()).add(unidentified);

        return Optional.empty();
    }

    public Collection<List<StopEntry>> values() {
        return spatialIndex.values();
    }

    public List<StopEntry> computeIfAbsent(String key,
            Function<? super String, ? extends List<StopEntry>> mappingFunction) {
        return spatialIndex.computeIfAbsent(key, mappingFunction);
    }

    public List<StopEntry> getOrDefault(String key, List<StopEntry> defaut) {
        return spatialIndex.getOrDefault(key, defaut);
    }

}
