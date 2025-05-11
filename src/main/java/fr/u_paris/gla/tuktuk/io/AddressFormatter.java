package fr.u_paris.gla.tuktuk.io;

public class AddressFormatter {

    /**
     * Formatte une adresse en séparant le numéro et la rue par une virgule.
     *
     * @param inputAddress l'adresse à formater
     * @return l'adresse formatée
     */
    public static String formatAddress(String inputAddress) {

        inputAddress = inputAddress.trim();
        // Divise adresse en mots
        String[] parts = inputAddress.split("\\s+");

        if (parts.length < 2) {
            return inputAddress;
        }
        String number = "";
        String street = "";

        if (parts[0].matches("\\d+[a-zA-Z]?")) {
            number = parts[0];
            street = String.join(" ", java.util.Arrays.copyOfRange(parts, 1, parts.length));
        } else {
            // Sinon adresse sans numéro
            street = String.join(" ", parts);
        }
        return (number.isEmpty() ? "" : number + ",") + street;
    }
}