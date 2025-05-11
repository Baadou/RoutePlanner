package fr.u_paris.gla.tuktuk.idfm;

import java.text.MessageFormat;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.utils.GPS;

/**
 * Fournit un flux de lignes CSV représentant des segments de trajet
 * extraits d’un ensemble de {@link TraceEntry}.
 * 
 * Pour chaque paire d’arrêts consécutifs dans chaque chemin de chaque trace,
 * génère une ligne CSV contenant les informations nécessaires (coordonnées,
 * distance, durée, etc.).
 */
public final class CSVStreamProvider {

    /** Formateur de coordonnées GPS (latitude/longitude). */
    private static final NumberFormat GPS_FORMATTER = NetworkFormat.getGPSFormatter();

    /** Formateur pour afficher les minutes et secondes (deux chiffres). */
    private static final NumberFormat MINUTES_SECOND_FORMATTER = NumberFormat.getInstance(Locale.ENGLISH);
    static {
        MINUTES_SECOND_FORMATTER.setMinimumIntegerDigits(2);
    }

    /** Nombre de secondes dans une minute. */
    private static final int SECONDS_IN_MINUTES = 60;

    /** Tableau de stockage temporaire des colonnes d’une ligne CSV. */
    private String[] line = new String[NetworkFormat.NUMBER_COLUMNS];

    /** Itérateur sur les {@link TraceEntry} à traiter. */
    private Iterator<TraceEntry> currentTrace;

    /** Itérateur sur les chemins ({@link Path}) de la trace en cours. */
    private Iterator<Path> currentPath = Collections.emptyIterator();

    /** Itérateur sur la table des horaires d’un chemin. */
    private Iterator<LocalTime> timeTable = Collections.emptyIterator();

    /** Itérateur sur les arrêts de début de segment. */
    private Iterator<StopEntry> currentSegmentStart = Collections.emptyIterator();

    /** Itérateur sur les arrêts de fin de segment. */
    private Iterator<StopEntry> currentSegmentEnd = Collections.emptyIterator();

    /** Carte pour éviter de répéter le même segment (départ→arrivée). */
    private Map<StopEntry, Set<StopEntry>> lineSegments = new HashMap<>();

    /** Arrêt de départ du segment courant. */
    private StopEntry start = null;

    /** Arrêt d’arrivée du segment courant. */
    private StopEntry end = null;

    /** Indique si un segment suivant a été préparé. */
    private boolean onNext = false;

    /** Indique s’il reste des segments à produire. */
    private boolean hasNext = false;

    /** Trace en cours de traitement (pour accès au type). */
    private TraceEntry trace;

    /**
     * Construit un fournisseur de flux CSV à partir d’un itérateur de traces.
     *
     * @param traces itérateur de {@link TraceEntry} à parcourir
     */
    public CSVStreamProvider(Iterator<TraceEntry> traces) {
        this.currentTrace = traces;
    }

    /**
     * Vérifie s’il existe un segment suivant à produire.
     * Cette méthode prépare le segment suivant en interne si nécessaire.
     *
     * @return true s’il existe encore un segment à produire
     */
    public boolean hasNext() {
        if (!this.onNext) {
            skipToNext();
        }
        return this.hasNext;
    }

    /**
     * Prépare le prochain segment à produire.
     *
     * Avance les itérateurs internes jusqu’à trouver un nouveau segment
     * non encore émis.
     */
    private void skipToNext() {
        if (this.onNext) {
            return;
        }
        while (!this.onNext) {
            if (!this.currentSegmentEnd.hasNext()) {
                skipToNextCandidatePath();
            }
            if (this.onNext) {
                return;
            }
            skipToNextNewSegment();
        }
    }

    /**
     * Extrait le prochain nouveau segment (paires d’arrêts) du chemin courant.
     *
     * Marque {@link #onNext} et {@link #hasNext} à true si un segment est trouvé.
     */
    private void skipToNextNewSegment() {
        do {
            this.start = this.currentSegmentStart.next();
            this.lineSegments.putIfAbsent(this.start, new HashSet<>());
            this.end = this.currentSegmentEnd.next();
        } while (this.lineSegments.get(this.start).contains(this.end)
                && this.currentSegmentEnd.hasNext());
        this.lineSegments.get(this.start).add(this.end);
        this.onNext = true;
        this.hasNext = true;
    }

    /**
     * Recherche le prochain chemin candidat ayant au moins deux arrêts.
     * 
     * Passe à la trace suivante si nécessaire.
     * Met à jour {@link #currentSegmentStart} et {@link #currentSegmentEnd}.
     */
    private void skipToNextCandidatePath() {
        currentSegmentStart = null;
        do {
            while (!this.currentPath.hasNext()) {
                if (!this.currentTrace.hasNext()) {
                    this.hasNext = false;
                    this.onNext = true;
                    return;
                }
                this.trace = this.currentTrace.next();
                this.currentPath = trace.getPaths().iterator();
                this.line[NetworkFormat.LINE_INDEX] = trace.lname;
                this.line[NetworkFormat.LINE_COLOR_INDEX] = trace.color;
                this.lineSegments.clear();
            }
            Path path = this.currentPath.next();
            this.timeTable = path.getTimeTable().iterator();
            this.timeTable.next(); // ignore le premier horaire
            this.currentSegmentEnd = path.iterator();
            if (this.currentSegmentEnd.hasNext()) {
                this.currentSegmentEnd.next(); // décaler d’un arrêt
                this.currentSegmentStart = path.iterator();
            }
        } while (currentSegmentStart == null);
    }

    /**
     * Produit la ligne CSV pour le segment courant et avance l’état.
     *
     * @return tableau de chaînes représentant la ligne CSV complète
     */
    public String[] next() {
        if (!this.onNext) {
            skipToNext();
        }
        this.onNext = false;

        fillStation(this.start, this.line, NetworkFormat.START_INDEX);
        fillStation(this.end, this.line, NetworkFormat.STOP_INDEX);

        double distance = GPS.distance(
                this.start.latitude, this.start.longitude,
                this.end.latitude, this.end.longitude);
        this.line[NetworkFormat.DISTANCE_INDEX] = NumberFormat.getInstance(Locale.ENGLISH).format(distance);

        long durationSeconds = NetworkFormat.estimateTravelSeconds(
                distance, trace.getType().toString());
        this.line[NetworkFormat.DURATION_INDEX] = formatTime(durationSeconds);

        this.line[NetworkFormat.VARIANT_INDEX] = Integer.toString(this.lineSegments.get(this.start).size() - 1);

        this.line[NetworkFormat.TRACE_TYPE_INDEX] = trace.getType().toString();
        this.line[NetworkFormat.DEPARTTIME_INDEX] = this.timeTable.next().toString();

        return Arrays.copyOf(this.line, this.line.length);
    }

    /**
     * Remplit les colonnes d’une station (nom et coordonnées) dans la ligne CSV.
     *
     * @param stop     arrêt à afficher
     * @param nextLine tableau de colonnes CSV
     * @param index    position de la première colonne à remplir
     */
    private static void fillStation(StopEntry stop, String[] nextLine, int index) {
        nextLine[index] = stop.lname;
        nextLine[index + 1] = MessageFormat.format(
                "{1}, {0}",
                GPS_FORMATTER.format(stop.latitude),
                GPS_FORMATTER.format(stop.longitude));
    }

    /**
     * Formate une durée en secondes sous la forme mm:ss.
     *
     * @param time durée en secondes
     * @return chaîne formatée « mm:ss »
     */
    private static String formatTime(long time) {
        return MessageFormat.format("{0}:{1}",
                MINUTES_SECOND_FORMATTER.format(time / SECONDS_IN_MINUTES),
                MINUTES_SECOND_FORMATTER.format(time % SECONDS_IN_MINUTES));
    }
}
