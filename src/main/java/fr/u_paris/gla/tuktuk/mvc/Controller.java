package fr.u_paris.gla.tuktuk.mvc;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Contrôleur de l’application suivant le modèle MVC.
 * Gère les interactions entre la vue et le modèle,
 * et exécute les opérations longues dans un thread séparé
 * pour éviter de bloquer l’interface utilisateur.
 */
public final class Controller {
    /**
     * Nom de la propriété pour le calcul du chemin.
     */
    public static final String PATH_PROPERTY = "path";
    /**
     * Nom de la propriété pour l’état de chargement.
     */
    public static final String LOADING_PROPERTY = "loading";
    /**
     * Nom de la propriété pour les suggestions du champ de départ.
     */
    public static final String START_COMPLETIONS_PROPERTY = "startCompletions";
    /**
     * Nom de la propriété pour les suggestions du champ de destination.
     */
    public static final String END_COMPLETIONS_PROPERTY = "endCompletions";
    /**
     * Nom de la propriété pour l’affichage du temps de trajet.
     */
    public static final String TRAVEL_TIME_PROPERTY = "travelTime";

    private Model model;

    /**
     * Initialise le contrôleur en liant la vue et le modèle.
     * Les modifications apportées à la vue déclenchent les mises à jour
     * correspondantes du modèle, exécutées dans un pool de threads
     * pour conserver la réactivité de l’interface.
     *
     * @param view la vue de l’application
     * @param m    le modèle de l’application
     */
    public Controller(View view, Model m) {
        this.model = m;
        model.addPropertyChangeListener(view);

        // pour éviter de bloquer l’interface, exécute les méthodes du modèle
        // dans un pool de threads séparé
        ExecutorService threadPool = Executors.newCachedThreadPool();

        view.onSubmit((start, end) -> threadPool.execute(() -> model.updatePath(start, end)));
        view.onEditStart(startInput -> threadPool.execute(() -> model.updateStartInput(startInput)));
        view.onEditEnd(endInput -> threadPool.execute(() -> model.updateEndInput(endInput)));
        view.onUpdateNetWork(() -> threadPool.execute(() -> model.updatestationMap()));
    }
}
