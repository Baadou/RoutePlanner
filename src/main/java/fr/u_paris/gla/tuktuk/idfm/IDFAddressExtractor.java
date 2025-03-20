package fr.u_paris.gla.tuktuk.idfm;

import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.Scanner;

//import org.apache.commons.lang3.ObjectUtils.Null;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.u_paris.gla.tuktuk.utils.CSVTools;

public class IDFAddressExtractor {

    private static final Logger LOGGER = Logger
            .getLogger(IDFMNetworkExtractor.class.getName());

    private static final String VAL_DOISE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-95/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-95/information/
    private static final String YVELINES_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-78/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-78/information/
    private static final String PARIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-paris/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-dadresses-nationale-ouverte-bano-paris/information/
    private static final String SEINE_ET_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-77/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-77/information/
    private static final String ESSONNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-91/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-91/information/
    private static final String VAL_DE_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-94/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-94/information/
    private static final String HAUTS_DE_SEINE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-92/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-92/information/
    private static final String SEINE_SAINT_DENIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-seine-saint-denis/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-dadresses-nationale-ouverte-bano-seine-saint-denis/information/
    private static final String[] LIENS = {VAL_DOISE_URL, YVELINES_URL, PARIS_URL, SEINE_ET_MARNE_URL, ESSONNE_URL, VAL_DE_MARNE_URL, HAUTS_DE_SEINE_URL, SEINE_SAINT_DENIS_URL};

    private static final String CSV_NAME = "src/main/resources/fr/u_paris/gla/tuktuk/AddressIDF.csv";

    /**
     * Adds the address in the line to the list
     * @param line The array of String containing the address to add
     * @param adresses The list of addresses
     */
    private static void addAdresse(String[] line, List<String[]> adresses) {
        if(line.length == 9) { //spécifiquement pour la seine saint denis car le csv n'a pas le même format
            String[] tmp = {line[1],line[2],line[4].split("'")[1],line[6],line[7]}; //numéro rue ville longitude latitude
            adresses.add(tmp);
        } else {
            String[] tmp = {line[2]+line[3],line[4],line[7],line[12],line[13]}; //numéro rue ville longitude latitude
            adresses.add(tmp);
        }
    }

    /**
     * Extracts all addresses in IDF into a single CSV file
     * @param destination The path to the destination file
     * @throws IOException
     */
    public static void extractAddresses(String destination) throws IOException {

        File f = new File(destination);
        boolean doFetch = true;
        if (f.exists()) {
            System.out.println("Address file already exists. Fetch anyway? (y/n)");
            String answer = "";
            Scanner scanner = new Scanner(System.in);
            while (answer == "") {
                answer = scanner.nextLine();
                if ((!answer.equals("y")) && (!answer.equals("n"))) {
                    System.out.println("Incorrect answer. Please input y or n");
                    answer = "";
                }
            }
            scanner.close();
            if (answer == "n") {
                doFetch = false;
            }
        }

        if (doFetch) {
            System.out.println("Fetching all addresses. This might take several minutes...");

            List<String[]> adresses = new ArrayList<>(); //adresse, coordonnées
            String[] header = {"numéro","rue","ville","longitude","latitude"}; //en-tête du CSV
            adresses.add(header);

            try {
                for (String departementURL : LIENS) {
                    System.out.println("Fetching "+departementURL+"...");
                    CSVTools.readCSVFromURL(departementURL,
                        (String[] line) -> addAdresse(line,adresses));

                }
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Error while reading the line paths", e);
            }

            Iterator<String[]> it = adresses.iterator();

            try {
                CSVTools.writeCSVToFile(CSV_NAME, Stream.iterate(it.next(), t -> it.hasNext(), t -> it.next()));
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, e, () -> MessageFormat.format("Could not write in file {0}", /*args[0]*/CSV_NAME));
            }

        }

        System.out.println("Done");
    }

    public static void main(String[] args) throws IOException {
        extractAddresses(CSV_NAME);
    }
}
