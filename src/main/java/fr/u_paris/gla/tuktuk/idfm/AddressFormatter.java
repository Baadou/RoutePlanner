package fr.u_paris.gla.tuktuk.idfm;

public class AddressFormatter {

    /**
     *  
     * @param inputAddress
     * @return address formated for the research in the csv file
     */
    public static String formatAddress(String inputAddress) {

        inputAddress = inputAddress.trim();
        // Divise adresse en mots
        String[] parts = inputAddress.split("\\s+");

        if (parts.length < 2){
            return inputAddress;
        }
        String number = "";
        String street = "";

        if (parts[0].matches("\\d+[a-zA-Z]?")) {
            number = parts[0]; // First : number
            street = String.join(" ", java.util.Arrays.copyOfRange(parts, 1, parts.length)); // select after the number
        } else {
            //if not number => street
            street = String.join(" ", parts);
        }

        // Formatte with ,
        return (number.isEmpty() ? "" : number + ",") + street;
    }
}