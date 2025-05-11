package fr.u_paris.gla.tuktuk.io;

import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;

/**
 * Classe utilitaire pour la gestion du format des horaires.
 * 
 * Définit les index des colonnes et fournit des méthodes pour analyser
 * et formater les données de planification des trajets.
 * 
 */
public final class ScheduleFormat {
    public static final int LINE_INDEX = 0;
    public static final int TRIP_SEQUENCE_INDEX = 1;
    public static final int TERMINUS_INDEX = 2;
    public static final int TIME_INDEX = 3;

    /** Constructeur privé pour classe utilitaire */
    private ScheduleFormat() {
    }

    /**
     * Lit une séquence de branchements à partir de sa représentation textuelle.
     *
     * @param representation la chaîne contenant les indices séparés par des
     *                       virgules
     * @return la liste des indices de branchement sous forme d'entiers
     */
    public static List<Integer> getTripSequence(String representation) {
        List<String> tmp = List.of(representation.split(","));
        return tmp.stream()
                .map(e -> Integer.valueOf(e.trim()))
                .toList();
    }

    /**
     * Fournit un formateur pour les horaires au format "HH:mm".
     *
     * @return un DateTimeFormatter configuré en mode permissif
     */
    public static DateTimeFormatter getTimeFormatter() {
        return DateTimeFormatter
                .ofPattern("HH:mm")
                .withResolverStyle(ResolverStyle.LENIENT);
    }
}
