package fr.u_paris.gla.tuktuk.mvc;

import java.beans.PropertyChangeListener;
import java.util.function.Consumer;

import fr.u_paris.gla.tuktuk.mvc.ViewImpl.UpdateHandler;

/**
 * Vue de l’application suivant le patron MVC.
 * Réagit aux changements de propriétés du modèle.
 */
public interface View extends PropertyChangeListener {

    /**
     * Enregistre un gestionnaire pour l’action de soumission.
     *
     * @param handler le SubmitHandler à appeler lors d’un clic sur le bouton de
     *                validation
     */
    public void onSubmit(SubmitHandler handler);

    /**
     * Enregistre un gestionnaire appelé lors de la modification du champ de départ.
     *
     * @param handler le gestionnaire qui reçoit le texte saisi dans le champ de
     *                départ
     */
    public void onEditStart(Consumer<String> handler);

    /**
     * Enregistre un gestionnaire appelé lors de la modification du champ d’arrivée.
     *
     * @param handler le gestionnaire qui reçoit le texte saisi dans le champ
     *                d’arrivée
     */
    public void onEditEnd(Consumer<String> handler);

    /**
     * Enregistre un gestionnaire pour la mise à jour du réseau
     *
     * @param handler le gestionnaire invoqué pour rafraîchir les données réseau
     */
    public void onUpdateNetWork(UpdateHandler handler);

}
