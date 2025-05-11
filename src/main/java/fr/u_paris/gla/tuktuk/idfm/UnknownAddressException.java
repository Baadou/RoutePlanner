package fr.u_paris.gla.tuktuk.idfm;

/**
 * Exception levée lorsque l'adresse d'une station est inconnue.
 */
public class UnknownAddressException extends Exception {
    public UnknownAddressException(String message) {
        super("Unknown address: " + message);
    }
}