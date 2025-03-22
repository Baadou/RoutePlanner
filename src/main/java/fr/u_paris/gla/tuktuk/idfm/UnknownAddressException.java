package fr.u_paris.gla.tuktuk.idfm;

public class UnknownAddressException extends Exception {
    public UnknownAddressException(String message) {
        super("Unknown address: "+message);
    }
}