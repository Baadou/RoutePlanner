package fr.u_paris.gla.tuktuk.idfm;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.Scanner;
import java.net.URISyntaxException;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;

import fr.u_paris.gla.tuktuk.idfm.AddressData.Coordinate;
import fr.u_paris.gla.tuktuk.io.AddressFormatter;
import fr.u_paris.gla.tuktuk.utils.CSVTools;

/**
 * Gestionnaire d’adresses pour l’Île-de-France.
 * <p>
 * Permet de récupérer les coordonnées GPS d’une adresse à partir d’un fichier
 * CSV local,
 * ou bien d’extraire et de générer ce fichier en téléchargeant les données
 * open-data
 * des départements de la région.
 */
public class IDFAddressManager {

    private static final String VAL_DOISE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-95/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String YVELINES_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-78/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String PARIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-paris/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String SEINE_ET_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-77/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String ESSONNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-91/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String VAL_DE_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-94/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String HAUTS_DE_SEINE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-92/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String SEINE_SAINT_DENIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-seine-saint-denis/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B";
    private static final String[] LIENS = {
            VAL_DOISE_URL, YVELINES_URL, PARIS_URL,
            SEINE_ET_MARNE_URL, ESSONNE_URL, VAL_DE_MARNE_URL,
            HAUTS_DE_SEINE_URL, SEINE_SAINT_DENIS_URL
    };

    /** Chemin relatif vers le fichier CSV local des adresses IDF. */
    public static final String CSV_PATH = "src/main/resources/fr/u_paris/gla/tuktuk/AddressIDF.csv";

    private static AddressData addresses = new AddressData();

    /**
     * Ajoute une adresse extraite du CSV départemental à la liste interne.
     *
     * @param line     tableau de champs bruts extraits d'une ligne CSV
     * @param adresses liste accumulée au format [numéro, rue, ville, latitude,
     *                 longitude]
     */
    private static void addAddress(String[] line, ArrayList<String[]> adresses) {
        if (line.length == 9) {
            // Format particulier pour Seine-Saint-Denis
            String[] tmp = {
                    line[1], // numéro
                    line[2], // rue
                    line[4].split("'")[1], // ville
                    line[6], // latitude
                    line[7] // longitude
            };
            adresses.add(tmp);
        } else {
            String[] tmp = {
                    line[2] + line[3], // numéro + suffixe
                    line[4], // rue
                    line[7], // ville
                    line[13], // latitude
                    line[12] // longitude
            };
            adresses.add(tmp);
        }
    }

    /**
     * Récupère les coordonnées GPS d’une adresse IDF.
     *
     * @param address adresse au format "numéro,rue,ville" ou "rue,ville"
     * @return tableau de deux éléments : [latitude, longitude]
     * @throws UnknownAddressException si l’adresse n’existe pas dans le CSV
     * @throws Exception               en cas d’erreur de lecture ou de parsing
     */
    public static double[] getCoordsFromAddress(String address) throws Exception {

        String[] split = address.split(",");
        String number = "";
        String street = "";
        String city = "";
        String latitude = "";
        String longitude = "";

        if (split.length == 3) {
            number = split[0].toLowerCase();
            street = split[1].toLowerCase();
            city = split[2].toLowerCase();
        } else {
            street = split[0].toLowerCase();
            city = split[1].toLowerCase();
        }

        Optional<double[]> res = getCoordsFromHashMap(city, street, number);
        if (res.isPresent()) {
            return res.get();
        }

        // Lecture du CSV sur disque
        Path p = Paths.get(CSV_PATH);
        Reader reader = Files.newBufferedReader(p);
        CSVParser parser = new CSVParserBuilder()
                .withSeparator(';')
                .withIgnoreQuotations(true)
                .build();
        CSVReader csvReader = new CSVReaderBuilder(reader)
                .withCSVParser(parser)
                .build();
        List<String[]> lignes = csvReader.readAll();
        Iterator<String[]> it = lignes.iterator();
        it.next(); // sauter l'en-tête

        if (number.isEmpty()) {
            // Recherche sans numéro
            while (it.hasNext()) {
                String[] s = it.next();
                addresses.addAddress(s);
                if (s[1].toLowerCase().equals(street)
                        && s[2].toLowerCase().equals(city)) {
                    latitude = s[3];
                    longitude = s[4];
                    break;
                }
            }
        } else {
            // Recherche avec numéro
            while (it.hasNext()) {
                String[] s = it.next();
                if (s[0].toLowerCase().equals(number)
                        && s[1].toLowerCase().equals(street)
                        && s[2].toLowerCase().equals(city)) {
                    addresses.addAddress(s);
                    latitude = s[3];
                    longitude = s[4];
                    break;
                }
            }
        }
        csvReader.close();

        if (latitude.isEmpty() && longitude.isEmpty()) {
            throw new UnknownAddressException(address);
        }

        return new double[] {
                Double.parseDouble(latitude),
                Double.parseDouble(longitude)
        };
    }

    /**
     * Recherche dans le cache mémoire les coordonnées d’une adresse
     * déjà chargée.
     *
     * @param city   nom de la ville (minuscules)
     * @param street nom de la rue (minuscules)
     * @param number numéro de la rue (chaîne vide si absent)
     * @return Optional contenant [latitude, longitude] ou empty si non trouvée
     */
    public static Optional<double[]> getCoordsFromHashMap(
            String city, String street, String number) {
        if (addresses == null) {
            addresses = new AddressData();
        }
        Optional<Coordinate> coord = addresses.getCoordination(city, street, number);
        return coord.map(c -> new double[] { c.latitude, c.longitude });
    }

    /**
     * Extrait toutes les adresses open-data des départements d’Île-de-France
     * et les écrit dans un unique fichier CSV local.
     *
     * @param destination chemin du fichier CSV de sortie
     * @throws IOException        si une erreur d’écriture survient
     * @throws URISyntaxException si une URL est mal formée
     */
    public static void extractAddresses(String destination)
            throws IOException, URISyntaxException {

        File f = new File(destination);
        boolean doFetch = true;
        if (f.exists()) {
            System.out.println("Le fichier existe déjà. Re-télécharger ? (y/n)");
            Scanner scanner = new Scanner(System.in);
            String answer = "";
            while (!answer.equals("y") && !answer.equals("n")) {
                answer = scanner.nextLine().trim().toLowerCase();
                if (!answer.equals("y") && !answer.equals("n")) {
                    System.out.println("Réponse incorrecte, tapez y ou n");
                }
            }
            scanner.close();
            if (answer.equals("n")) {
                doFetch = false;
            }
        }

        if (doFetch) {
            System.out.println("Téléchargement des adresses (plusieurs minutes)...");
            ArrayList<String[]> adresses = new ArrayList<>();
            String[] header = { "numéro", "rue", "ville", "latitude", "longitude" };
            adresses.add(header);

            for (String url : LIENS) {
                System.out.println("Téléchargement de " + url + "...");
                CSVTools.readCSVFromURL(url, line -> addAddress(line, adresses));
            }

            System.out.println("Écriture du CSV...");
            Iterator<String[]> it = adresses.iterator();
            CSVTools.writeCSVToFile(
                    CSV_PATH,
                    Stream.iterate(it.next(), t -> it.hasNext(), t -> it.next()));
        }

        System.out.println("Terminé");
    }

    /**
     * Fournit jusqu’à 20 suggestions d’adresses à partir d’un prefixe saisi.
     *
     * @param prefix  début de saisie de l’utilisateur
     * @param csvPath chemin vers le CSV local d’adresses
     * @return liste d’adresses affichables, formatées "num rue_ville_(lat,lon)"
     * @throws IOException si une erreur de lecture du fichier survient
     */
    public static List<String> getAddressSuggestions(
            String prefix, String csvPath) throws IOException {
        List<String> suggestions = new ArrayList<>();
        String formatted = AddressFormatter.formatAddress(prefix).toLowerCase();

        try (Reader reader = Files.newBufferedReader(Paths.get(csvPath))) {
            CSVParser parser = new CSVParserBuilder()
                    .withSeparator(';')
                    .withIgnoreQuotations(true)
                    .build();
            CSVReader csvReader = new CSVReaderBuilder(reader)
                    .withCSVParser(parser)
                    .build();

            String[] row;
            while ((row = csvReader.readNext()) != null) {
                if (row.length < 5)
                    continue;
                String num = row[0].trim();
                if (num.equals("numéro"))
                    continue; // en-tête
                String street = row[1].trim();
                String city = row[2].trim();
                String lat = row[3].trim();
                String lon = row[4].trim();

                String searchable = (num + "," + street + "," + city).toLowerCase();
                if (searchable.startsWith(formatted)) {
                    String disp = num + " " + street + "_" + city
                            + "_(" + lat + "," + lon + ")";
                    suggestions.add(disp);
                    if (suggestions.size() >= 20)
                        break;
                }
            }
        } catch (CsvValidationException e) {
            e.printStackTrace();
        }

        return suggestions;
    }
}
