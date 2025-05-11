package fr.u_paris.gla.tuktuk.mvc;

/**
 * Interface pour gérer la soumission de données.
 * 
 * Contient une méthode pour traiter les données soumises
 * sous forme de chaînes de caractères représentant le début et la fin d'un
 * intervalle.
 */
@FunctionalInterface
public interface SubmitHandler {
    public void handleSubmit(String start, String end);
}
